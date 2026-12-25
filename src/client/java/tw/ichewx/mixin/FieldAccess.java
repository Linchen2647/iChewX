package tw.ichewx.mixin;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.function.Predicate;
@Mixin(TextFieldWidget.class)
public interface FieldAccess {
    @Accessor("maxLength") int ichewx$max();
    @Accessor("selectionEnd") int ichewx$end();
    @Accessor("firstCharacterIndex") int ichewx$first();
    @Accessor("textX") int ichewx$x();
    @Accessor("textY") int ichewx$y();
    @Accessor("textPredicate") Predicate<String> ichewx$accept();
}
