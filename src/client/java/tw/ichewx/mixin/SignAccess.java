package tw.ichewx.mixin;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.client.util.SelectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(AbstractSignEditScreen.class)
public interface SignAccess {
    @Accessor("messages") String[] ichewx$messages();
    @Accessor("currentRow") int ichewx$row();
    @Accessor("selectionManager") SelectionManager ichewx$selection();
}
