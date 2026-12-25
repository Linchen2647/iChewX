# iChewX

Minecraft Java Edition 1.21.11 的臺灣大千注音客戶端模組。離線路徑由 libchewing 提供，不需要 Fcitx5、網路、API Key 或伺服器端模組；AI 是預設關閉、只在玩家按下解碼鍵後才發出一次請求的選配功能。

![M5 本地候選框](docs/evidence/m5/local.png)
![M5 設定與即時預覽](docs/evidence/m5/settings.png)

> **目前是公開原始碼開發快照，不是公開發行版。** 專案尚未選定授權；Public 可讀不代表授予使用、修改或再散布權。libchewing-data 的個別再散布條款仍待法律稽核。`-PpersonalNative` 產物僅供本機私人測試，不得公開再散布。詳見 `THIRD_PARTY_NOTICES`。

## 已可玩功能

- 臺灣標準大千鍵位、五聲、libchewing 片語與同音候選；原始按鍵獨立保存，不完整音節仍可修改和手動解碼。
- 聊天、鐵砧、創造搜尋、世界／伺服器名稱使用 `TextFieldWidget`；告示牌和書本有專用實驗性 Adapter。
- 候選框跟隨原版游標、水平／直向、1–9 項、換頁、長句換行、GUI 縮放、上下換邊、滑鼠與明確選字後的數字鍵。
- 首次 Enter 只填入，放開後第二次 Enter 才讓原版送出。等待 AI 時 Enter 只建立一次預約，repeat 不累積也不送出。
- Shift 單按切中英；Shift 組合不切。`/`、原版命令補全、控制鍵和空白聊天欄優先讓路。
- F8 設定入口；Mod Menu 17.0.1 是選配。八個繁中／英文分頁、搜尋、逐項重設、草稿／套用／取消、共用即時預覽、改鍵、診斷和詞庫管理。
- 選配 Chat Completions（OpenAI-compatible）與獨立 OpenAI Decisions choice adapter；無串流、無 redirect、無 SDK retry、無自動換供應商。
- SQLite 只學習玩家確認且非敏感的公開聊天候選；背景單一 owner、交易、固定詞、搜尋、刪除、清空、JSON 匯入匯出、無痕模式和損毀降級。

## 安裝（Prism Launcher，私人 Linux x86_64 測試）

需求：Minecraft 1.21.11、Java 21、Fabric Loader 0.20.1、Fabric API 0.141.6+1.21.11。Mod Menu 可有可無。

```bash
./tools/prepare-linux.sh
./gradlew clean build -PpersonalNative
sha256sum build/libs/ichewx-0.1.0-dev.jar
```

1. 在 Prism 建立全新的 1.21.11 Fabric 實例，不要覆蓋正式存檔。
2. 把 `build/libs/ichewx-0.1.0-dev.jar` 與 Fabric API 放進實例的 `mods/`。
3. 保留原始 JAR 作為雜湊對照。這不是 sources JAR。
4. 聊天按 `T`，輸入 `su3cl3`（ㄋㄧˇㄏㄠˇ）；第一次 Enter 填入「你好」，放開再按才送出。
5. F8 開設定。發生重複輸入或 Fcitx5 截走遊戲鍵時，先把 Fcitx5 切到關閉；需要系統輸入法時將模式改成「系統輸入法直通」。iChewX 不會改全域桌面設定。

一般 `./gradlew build` 不內附未獲公開散布許可的 native/data；開發執行會使用 `-Dichewx.native=<repo>/.local/chewing/usr`。不支援的平台與載入失敗會保留原版輸入並在相容性頁顯示原因。

## 操作

| 操作 | 組字時 | 無組字時 |
|---|---|---|
| Enter | 第一候選／目前候選填入 | 原版送出 |
| Tab | AI 開啟且聊天安全時，單次生成 | 原版命令補全／切焦點 |
| Shift+Tab | 明確重試 | 原版 |
| Ctrl+Tab | 僅官方 Decisions 設定可用時重排目前候選 | 原版 |
| ↓／↑／←／→ | 開始／移動候選，或移動組字游標 | 原版 |
| 1–9 | 進入選字後才選號 | 原版大千注音鍵 |
| Esc | 取消等待 → 取消選字 → 清組字 → 原版關窗 | 原版 |
| F8 | 設定 | 設定 |

## AI 與資料

AI 預設關閉。設定只保存 Base URL、模型與**環境變數名稱**，不保存金鑰。遠端 URL 必須是 HTTPS；HTTP 只允許 localhost。Chat Completions 請求只有在有效聊天組字中按解碼鍵時產生；一般輸入、開關介面、加入世界、詞庫命中都不會請求。連線測試使用合成資料，但仍可能計費。

History 預設關閉。啟用「最近」或「整場」後，只有可驗證的公開玩家訊息會在手動解碼時送出；本地以 P1、P2 匿名說話者，不傳玩家名。私訊類型、非玩家系統訊息、過濾訊息、指令、網址、IP、UUID、token 樣式與常見密碼欄會排除。訊息本文仍可能含個資，匿名不保證去識別。無痕模式不傳 History、不讀寫詞庫；手動解碼仍會傳目前組字。

設定檔：`config/ichewx.json`。本機資料：`ichewx/chewing.dat`、`ichewx/words.sqlite*`、`ichewx/backup.json`、驗雜湊 native cache。完整卸載前先從詞庫頁匯出，關閉遊戲後移除 mod，再自行刪除這些路徑。

## 開發

```bash
./tools/prepare-linux.sh
./gradlew clean test
./gradlew clean build
```

Java 21 與 Gradle Wrapper 9.8.0 已鎖定；Wrapper SHA-256 在 `gradle-wrapper.properties`。測試不依賴 sleep，使用可控 Future 和 loopback HTTP server。更多命令、實機矩陣、未驗項和證據見 `docs/TESTING.md`、`docs/COMPATIBILITY.md`、`docs/PERFORMANCE.md`、`docs/JAR-SIZE.md`、`docs/UI.md`、`docs/PLAN.md`。CI 只執行不含私人 native/data 的普通 build，不需要金鑰，也不建立 Release 或上傳模組 JAR。

公開 Adapter 範例：

```java
TextInputAdapter.register(screen -> screen instanceof MyEditor e
    ? new MyAdapter(e) // identity/text/cursor/end/limit/x/y/replace
    : null);
```

第三方 Adapter 永遠是離線路徑，不會取得 History、AI 或詞庫學習權限；API 仍在開發版，穩定前可能變更。完整生命週期、驗證與 fail-closed 規則見 `docs/ADAPTER_API.md`。
