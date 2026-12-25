# TextInputAdapter API（開發中）

`tw.ichewx.api.TextInputAdapter` 讓第三方 Fabric client mod 將自訂文字編輯器接到 iChewX 的**離線**組字路徑。API 在 0.1.0-dev 尚未穩定。

```java
Function<Screen, TextInputAdapter> provider = screen ->
    screen instanceof MyEditorScreen editor && editor.myField().isFocused()
        ? new MyAdapter(editor.myField()) : null;
TextInputAdapter.register(provider);
// 模組停用或生命週期結束：
TextInputAdapter.unregister(provider);
```

Adapter 必須在 client thread 回傳：

- `identity()`：焦點 editor 的穩定且唯一物件；換欄位必須換 identity。
- `text()/cursor()/end()`：UTF-16 index，與 Minecraft widget 一致。
- `limit()`：原版或模組實際長度上限。
- `x()/y()`：GUI pixel 中的 insertion cursor anchor。
- `replace(value)`：只取代目前 selection；先套用原編輯器 validator，成功且結果精確吻合才回傳 true。

## 安全與相容性契約

1. Provider 只能在對應畫面、可寫且 focused 時回傳 Adapter，其他情況回傳 null。
2. 不要傳送封包或繞過原 widget validation；iChewX 只要求一次 selection replacement。
3. 第三方 Adapter 永遠停用 AI、History 與詞庫學習，不會取得那些資料。
4. Registry 使用 `CopyOnWriteArrayList`；單一 optional provider 的 `RuntimeException`／`LinkageError` 會 fail closed，不影響其他 provider。仍應避免在 provider class 靜態初始化直接引用選配模組類別。
5. `unregister` 應在整合生命週期結束時呼叫，避免 dev hot reload 或重複初始化累積 provider。
6. 畫面、焦點、游標、selection 或文字改變會使 pending ticket 失效；Adapter 必須忠實回報狀態。

最低驗收：輸入、游標移動、selection replace、Backspace/Delete、Enter/Esc、重開 GUI、焦點轉移、舊 async completion 不寫入新欄位，以及缺少 optional dependency 時不發生 `ClassNotFoundException`。
