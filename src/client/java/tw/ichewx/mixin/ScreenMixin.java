package tw.ichewx.mixin;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tw.ichewx.IChewX;
@Mixin(Screen.class)
abstract class ScreenMixin {
    @Inject(method="renderWithTooltip", at=@At("TAIL"))
    private void ichewx$draw(DrawContext ctx, int x, int y, float delta, CallbackInfo ci) {
        IChewX.INSTANCE.draw(ctx,(Screen)(Object)this);
    }
}
