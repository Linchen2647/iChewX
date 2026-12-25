package tw.ichewx.mixin;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tw.ichewx.IChewX;
@Mixin(Keyboard.class)
abstract class KeyboardMixin {
    @Inject(method="onKey", at=@At("HEAD"), cancellable=true)
    private void ichewx$key(long window, int action, KeyInput key, CallbackInfo ci) {
        if (IChewX.INSTANCE.key(window,action,key)) ci.cancel();
    }
    @Inject(method="onChar", at=@At(value="INVOKE", target="Lnet/minecraft/client/gui/screen/Screen;charTyped(Lnet/minecraft/client/input/CharInput;)Z"), cancellable=true)
    private void ichewx$character(long window, CharInput input, CallbackInfo ci) {
        if (IChewX.INSTANCE.character(input)) ci.cancel();
    }
}
