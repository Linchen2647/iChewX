package tw.ichewx.mixin;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tw.ichewx.IChewX;
@Mixin(Mouse.class)
abstract class MouseMixin {
    @Inject(method="onMouseButton", at=@At("HEAD"), cancellable=true)
    private void ichewx$click(long window, MouseInput input, int action, CallbackInfo ci) {
        if (action == 1 && input.button() == 0 && IChewX.INSTANCE.click(window)) ci.cancel();
    }
}
