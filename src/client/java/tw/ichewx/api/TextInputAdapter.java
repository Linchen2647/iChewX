package tw.ichewx.api;

import net.minecraft.client.gui.screen.Screen;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** Client thread only. Identity must be stable and unique per focused, writable editor.
 * Custom adapters are always offline: no history, AI, or learning. */
public interface TextInputAdapter {
    Object identity();
    String text();
    int cursor();
    int end();
    int limit();
    int x();
    int y();
    boolean replace(String value);
    static void register(Function<Screen,TextInputAdapter> provider) { Registry.providers.add(Objects.requireNonNull(provider)); }
    static void unregister(Function<Screen,TextInputAdapter> provider) { Registry.providers.remove(provider); }
    static TextInputAdapter find(Screen s) {
        for(var factory:Registry.providers) {
            try { var target=factory.apply(s); if(target!=null) return target; }
            catch(RuntimeException | LinkageError ignored) { /* optional integration is fail-closed */ }
        }
        return null;
    }
}
final class Registry {
    static final List<Function<Screen,TextInputAdapter>> providers=new CopyOnWriteArrayList<>();
}
