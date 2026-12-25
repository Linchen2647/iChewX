package tw.ichewx.mixin;
import net.minecraft.client.gui.screen.multiplayer.AddServerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(AddServerScreen.class)
public interface ServerAccess { @Accessor("serverNameField") TextFieldWidget ichewx$name(); }
