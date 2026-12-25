package tw.ichewx.mixin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tw.ichewx.IChewX;
@Mixin(MinecraftClient.class)
abstract class ClientMixin {
    @Inject(method="onWindowFocusChanged",at=@At("HEAD"))
    private void ichewx$focus(boolean focused,CallbackInfo info) {
        if(!focused && IChewX.INSTANCE!=null) IChewX.INSTANCE.detach();
    }
    @Inject(method="setScreen",at=@At("HEAD"))
    private void ichewx$screen(Screen screen,CallbackInfo info) {
        if(IChewX.INSTANCE!=null) IChewX.INSTANCE.detach();
    }
}
