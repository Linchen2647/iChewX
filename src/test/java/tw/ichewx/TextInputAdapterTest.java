package tw.ichewx;

import org.junit.jupiter.api.Test;
import tw.ichewx.api.TextInputAdapter;
import java.util.function.Function;
import net.minecraft.client.gui.screen.Screen;
import static org.junit.jupiter.api.Assertions.*;

class TextInputAdapterTest {
    @Test void optionalProviderFailureIsIsolated() {
        Function<Screen,TextInputAdapter> bad=screen->{throw new NoClassDefFoundError("optional/mod/Editor");};
        TextInputAdapter.register(bad);
        try { assertNull(TextInputAdapter.find(null)); }
        finally { TextInputAdapter.unregister(bad); }
    }
}
