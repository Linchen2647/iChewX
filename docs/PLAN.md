# iChewX 開發進度

依賴順序：M0 → M1 → M2 → M3 → M4；M5 可在 M2 後平行，M6 需完成授權與矩陣。

- [x] **M0 可行性**：獨立 Git 工作區、Java 21、Fabric 1.21.11、真實鍵序、libchewing 子程序／JNA ABI、X11／XWayland／Wayland 後端辨識。
- [x] **M1 第一條可玩路徑**：無網路、無 Fcitx5 下打「你好」，候選、修改、滑鼠、第一 Enter 上屏、第二 Enter 送出、Mint 像素 UI、F8 入口。
- [x] **M2 日常輸入（核心）**：Shift、焦點／世界清除、原版命令補全、選取取代、共用預覽、原子設定、多欄位 Adapter。特殊欄位逐項真人驗收仍列 M5。
- [x] **M3 非同步（核心）**：假服務、Tab 明確生成、1 ms 預約、History、取消、timeout、bounded JSON、request count、Chat Completions。真實付費端點未測。
- [x] **M4 記憶與重排（核心）**：SQLite、詞頻／時間衰減／固定／無痕／搜尋／清除／匯入匯出、獨立 Decisions adapter。設定 UI 是密集清單，不是完整表格式詞庫編輯器。
- [x] **M5 相容與美化（可獨立完成範圍）**：候選框／設定精修、共享 geometry/hitbox、資源重載、optional Adapter fail-closed、CPU benchmark、JAR 分析與公開原始碼文件完成。外部依賴／真人環境矩陣依狀態標為 PARTIAL、NOT TESTED 或 UNAVAILABLE，不阻擋開發快照。
- [ ] **M6 發布候選**：私人 Linux x86_64 JAR 已乾淨載入；公開 release 被「未選專案授權＋詞庫與 Rust dependency 再散布稽核」阻擋。Windows、macOS、Linux arm64 未支援。

## 已知最高風險

1. Fcitx5 Wayland compositor protocol 可在 GLFW 前攔截普通鍵；不能跨桌面可靠強制關閉。
2. Native crash 無法由 JVM 復原；核心 ABI 已以 JUnit 驗證，但獨立 JVM subprocess smoke 已整合；更多平台仍需同樣隔離驗證。
3. 內附詞庫可用且有精確雜湊，但再散布義務未確認，所以成品只能私人測試。
4. Mixin descriptor 已對 1.21.11 Yarn build.6 實際位元碼核對；Minecraft 小版本更新必須重驗。
5. AI 回覆永不送出訊息或執行指令；輸入驗證與 ticket 防競態已有測試，真實供應商能力仍可能不同。

下一步是 M6 前置：完成 libchewing/libchewing-data 對應來源、授權文本和 relinking 法務稽核，補齊第三方模組、特殊欄位、解析度／GUI Scale 與 mod-only 記憶體真人矩陣。未完成前不得建立 binary Release。
