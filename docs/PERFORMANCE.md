# M5 效能量測

狀態：**PASS（CPU 核心路徑）／PARTIAL（實際 Overlay GPU 與增量記憶體）**。量測日期 2026-12-25；Arch Linux x86_64、Linux 7.3.9-zen1、Ryzen 7 5700X（8C/16T）、32 GiB RAM、Microsoft OpenJDK 21.0.7。JUnit 微基準在熱身後以 `System.nanoTime()` 量測，沒有網路、沒有付費 API；數值是 Xvfb／軟體渲染開發環境，不代表 RX 6800 XT 或遠端 API。

```bash
./gradlew --offline test --tests tw.ichewx.PerformanceTest --info
```

| 路徑 | 樣本 | P50 | P95 | P99 | 最大 |
|---|---:|---:|---:|---:|---:|
| 組字 edit + 本地候選函式 | 20,000 | <0.001 ms | 0.001 ms | 0.001 ms | 0.035 ms |
| OverlayGeometry 布局 | 20,000 | <0.001 ms | 0.002 ms | 0.003 ms | 0.096 ms |
| AI payload JSON 組裝 | 20,000 | 0.006 ms | 0.011 ms | 0.017 ms | 4.199 ms |
| SQLite immutable snapshot lookup | 20,000 | 0.001 ms | 0.001 ms | 0.005 ms | 1.100 ms |
| libchewing `su3cl3` lookup | 2,000 | 0.308 ms | 0.505 ms | 0.582 ms | 4.446 ms |

結論：已量測路徑的 P99 低於 8 ms；一般純 Java 按鍵狀態轉移遠低於 1 ms。網路等待由 `CompletableFuture` 處理，Enter 預約不等待 Future，因此 client-thread 阻塞為 0 ms（RaceTest 覆蓋同 tick、1 ms、repeat 與 release）。遊戲診斷頁另外記錄最近一次 key、首個 render callback 與 API 完成時間，但不是分位數。

## 記憶體與生命週期

Xvfb Loom client 在世界載入後整個 JVM RSS 約 868 MiB；這包含 Minecraft、Fabric、開發類路徑、LWJGL 與軟體 renderer，不能歸因為 iChewX 增量。尚無可信的 mod-only heap/native/RSS 差分，故 `<50 MiB` 目標標為 **NOT TESTED**。已確認：Decoder 與 SQLite 各一條 daemon executor；離開 client 時關閉；動畫只讀單調時間，不建立 thread；候選 layout 只在可見組字時執行，候選字寬與固定狀態寬度會快取；資源重載會 invalidate renderer；SQLite client-thread lookup 只讀最多 5,000 筆 immutable snapshot。

## 尚缺

- DrawContext 真正 GPU 提交與首幀光子延遲：**UNAVAILABLE**（Xvfb 無可靠 GPU/顯示量測）。
- 冷啟動與 RX 6800 XT 實機分布：**NOT TESTED**。
- 真實遠端 API P50/P95/P99：**NOT TESTED**，本輪禁止使用付費端點；loopback 僅驗證 correctness。
- mod-only heap/native/RSS：**NOT TESTED**，需 profiler 或可比較的無模組控制組。
