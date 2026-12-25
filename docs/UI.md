# M5 UI 與視覺規格

## Candidate overlay

遊戲與設定預覽共用 `Overlay` 及純 Java `OverlayGeometry`。幾何全部使用 GUI pixel：1 px `#454B54` 邊框、`#171A1F` 背景、`#F2F4F7` 主文字與 `#AAB2BD` 次文字；Mint accent 為 `#84E6C1`。同一 Layout 同時供 render 與 hitbox，固定 12×12 鍵帽，能區分 selected／hover／pressed。

布局先 clamp 至 3 px gutter，避開正在編輯欄位，依可用空間上下翻轉；水平不足時縮小 page，再切成直向並換行。使用者偏好不被寫回，空間恢復即回復。等待動畫每 300 ms 依 `System.nanoTime()` 更新，不建立執行緒；「減少動態」或關閉動畫時不循環。資源／字型重載會丟棄 renderer layout。

實機 Before：`docs/evidence/local.png`。M5 After：`docs/evidence/m5/local.png`。設定畫面：`docs/evidence/m5/settings.png`。這些是隔離 Xvfb 世界中的實際畫面，沒有真實帳號、聊天或伺服器資料。

## Settings

八個水平分頁保留原版 widget。選中分頁有 accent underline；搜尋有 × 清除；候選數使用 `− / 1–9 直接輸入 / +`；boundary button 會 disabled。草稿與已套用設定分離，未套用時顯示金色提示。Cancel/Esc 進入明確「繼續編輯／放棄變更」二選一，不儲存即不套用。

候選與外觀分頁保留獨立深色 Live Preview 區，其狀態按鈕可循環本地、等待、預約、成功、錯誤；只建立草稿 `Options` 與共享 renderer，不存檔、不連線、不讀寫 Composition 或個人詞庫。窄 header 會裁短 backend 文字，hover 顯示完整 tooltip。

## 視覺驗收狀態

| 項目 | 狀態 | 備註 |
|---|---|---|
| 854×480、實際 GUI Scale 2、Mint、明亮背景 | PASS | M5 local/settings 實機圖 |
| 水平候選、鍵帽、page、chat/hotbar 避讓 | PASS | 實機＋8 項 geometry tests |
| 極窄、邊界、長句、直向、GUI pixel scale | PASS | 自動化 layout/hitbox tests |
| 等待／預約／成功／錯誤 renderer | PASS | 共用 preview renderer；舊 M3 實機網路狀態圖保留 |
| Vanilla/Amethyst/Redstone/Ender/Custom | PARTIAL | accent 邏輯與 preview 可操作；未逐一保存 M5 實機圖 |
| Scale 1/3/4/Auto、720p/1080p/1440p | NOT TESTED | 本機隔離 driver 固定 854×480 |
| 替代高解析繁中字型資源包 | NOT TESTED | 未找到並審核可提交資源；不內嵌大型 CJK 字型 |
| Emoji／全半形／ㄅ～ㄦ與五聲 | PARTIAL | TextRenderer 與 code-point cursor 路徑；未完成完整替代字型實機矩陣 |
