package tw.ichewx.mixin;
import net.minecraft.client.gui.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(EditBox.class)
public interface EditAccess { @Accessor("selectionEnd") int ichewx$end(); }
