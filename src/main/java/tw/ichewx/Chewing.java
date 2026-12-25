package tw.ichewx;

import com.sun.jna.*;
import java.nio.file.*;
import java.util.*;

/** One owner. Each lookup is a deterministic replay, never a learned or submitted edit. */
public final class Chewing implements AutoCloseable {
    interface Api extends Library {
        Pointer chewing_new3(String system, String user, String files, Pointer logger, Pointer data);
        void chewing_delete(Pointer c);
        int chewing_Reset(Pointer c);
        void chewing_set_autoLearn(Pointer c, int disabled);
        void chewing_set_phraseChoiceRearward(Pointer c, int rearward);
        int chewing_handle_Default(Pointer c, int key);
        int chewing_handle_Space(Pointer c);
        int chewing_handle_Down(Pointer c);
        int chewing_handle_Enter(Pointer c);
        Pointer chewing_commit_String_static(Pointer c);
        Pointer chewing_buffer_String_static(Pointer c);
        Pointer chewing_bopomofo_String_static(Pointer c);
        int chewing_cand_TotalChoice(Pointer c);
        Pointer chewing_cand_string_by_index_static(Pointer c, int index);
        int chewing_cand_list_has_next(Pointer c);
        int chewing_cand_list_next(Pointer c);
    }
    public static final String KEYS = "1qaz2wsxedcrfv5tgbyhnujm8ik,9ol.0p;/-6347 ";
    private static final String PHONES = "ㄅㄆㄇㄈㄉㄊㄋㄌㄍㄎㄏㄐㄑㄒㄓㄔㄕㄖㄗㄘㄙㄧㄨㄩㄚㄛㄜㄝㄞㄟㄠㄡㄢㄣㄤㄥㄦˊˇˋ˙ ";
    private final Thread owner = Thread.currentThread();
    private final Api api;
    private Pointer ctx;

    public Chewing(Path dir) throws Exception {
        Path root = NativeFiles.prepare(dir.resolve("cache"));
        Files.createDirectories(dir);
        api = Native.load(root.resolve("lib/libchewing.so.3.3.1").toString(), Api.class,
            Map.of(Library.OPTION_STRING_ENCODING, "UTF-8"));
        ctx = api.chewing_new3(root.resolve("share/libchewing").toString(), dir.resolve("chewing.dat").toString(),
            "word.dat,tsi.dat", null, null);
        if (ctx == null) throw new IllegalStateException("dictionary");
    }
    public static String display(String keys) {
        StringBuilder result = new StringBuilder();
        for (char key : keys.toCharArray()) {
            int i = KEYS.indexOf(key);
            result.append(i < 0 ? key : PHONES.charAt(i));
        }
        return result.toString();
    }
    // *_static pointers are borrowed; copy immediately, never call chewing_free on them.
    private String read(Pointer value) { return value == null ? "" : value.getString(0, "UTF-8"); }
    private void check() {
        if (owner != Thread.currentThread() || ctx == null) throw new IllegalStateException("context owner");
    }
    private boolean replay(String keys) {
        check();
        api.chewing_Reset(ctx);
        api.chewing_set_autoLearn(ctx, 1); // AUTOLEARN_DISABLED, not zero
        api.chewing_set_phraseChoiceRearward(ctx, 1);
        int syllables = 0;
        for (char key : keys.toCharArray()) {
            if (KEYS.indexOf(key) < 0) return false;
            if (key == ' ') api.chewing_handle_Space(ctx); else api.chewing_handle_Default(ctx, key);
            if (" 6347".indexOf(key) >= 0) syllables++;
        }
        String text = read(api.chewing_buffer_String_static(ctx));
        return syllables > 0 && text.codePointCount(0, text.length()) == syllables &&
            read(api.chewing_bopomofo_String_static(ctx)).isEmpty() && read(api.chewing_commit_String_static(ctx)).isEmpty();
    }
    public List<String> lookup(String keys) {
        if (!replay(keys)) return List.of();
        String text = read(api.chewing_buffer_String_static(ctx));
        Set<String> rows = new LinkedHashSet<>();
        rows.add(text);
        api.chewing_handle_Down(ctx);
        for (int group = 0; group < 8; group++) {
            int count = Math.min(128, api.chewing_cand_TotalChoice(ctx));
            for (int i = 0; i < count; i++) {
                String suffix = read(api.chewing_cand_string_by_index_static(ctx,i));
                int n = suffix.codePointCount(0, suffix.length());
                if (n > 0 && n <= text.codePointCount(0, text.length()))
                    rows.add(text.substring(0, text.offsetByCodePoints(text.length(), -n)) + suffix);
            }
            if (api.chewing_cand_list_has_next(ctx) != 1) break;
            api.chewing_cand_list_next(ctx);
        }
        return List.copyOf(rows);
    }
    String commitProbe(String keys) {
        if (!replay(keys)) return "";
        api.chewing_handle_Enter(ctx);
        return read(api.chewing_commit_String_static(ctx));
    }
    @Override public void close() { check(); api.chewing_delete(ctx); ctx = null; }
}
