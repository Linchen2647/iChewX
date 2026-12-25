# M5 JAR 體積分析

2026-12-25 以同一原始碼分別執行 `./gradlew --offline clean build` 與 `./gradlew --offline clean build -PpersonalNative`，先複製到 Git 忽略的 `.local/artifacts/{normal,personal}/`，避免同名產物覆蓋。ZIP 時戳固定為 1980-01-01，順序可重現。

| 產物 | ZIP | 解壓總量 | SHA-256 | 公開 |
|---|---:|---:|---|---|
| normal | 14,421,560 B (13.75 MiB) | 14,576,697 B | `72592ff89cd8eb8beeefbe282664c9fe8c92e4a2f4c29bf597916a93af562e9c` | 原始碼倉庫不附 JAR |
| personalNative | 17,023,214 B (16.24 MiB) | 20,512,117 B | `7b0efc401346b77c2593665ecba1031dccff83117063797f28feb278f5fe03a3` | **不得公開上傳** |

## 壓縮內容

| 類別 | normal ZIP / 解壓 | personal ZIP / 解壓 | personal ZIP 占比 |
|---|---:|---:|---:|
| sqlite-jdbc nested JAR | 14,309,460 / 14,346,963 B | 同左 | 84.05% |
| libchewing data | 未打包 | 2,089,612 / 4,795,884 B | 12.28% |
| libchewing `.so` | 未打包 | 510,440 / 1,139,536 B | 3.00% |
| iChewX classes | 87,518 / 187,311 B | 同左 | 0.52% |
| notices | 10,486 / 28,494 B | 同左 | 0.06% |
| assets/translations | 4,769 / 11,689 B | 同左 | 0.03% |
| metadata/other | 約 1.1 KiB / 2.2 KiB | 約同左 | <0.01% |

JNA 由 Minecraft runtime 提供，沒有嵌入；普通 JAR 沒有 libchewing/native/data。sqlite-jdbc 自身是跨平台 nested JAR，內含其 upstream 多平台 native，這是 normal 體積主因。M5 不刪除其中檔案：任意裁切會改變跨平台規劃、ServiceLoader/native extraction 與 upstream 支援面，沒有足夠 runtime 矩陣證明安全。未發現重複 nested JAR。M5 僅新增約數十 KiB classes，沒有新增重量 GUI framework 或字型。
