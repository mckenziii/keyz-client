package free.minced.mixin.misc;

import free.minced.modules.impl.misc.NameProtect;
import net.minecraft.client.font.TextRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * NameProtect: every string the game draws goes through drawLayer(String, float, float, int, boolean) (both draw
 * methods and the shadow pass), and is measured by getStringWidth, so names are replaced in both and centered text
 * still lines up.
 */
@Mixin(TextRenderer.class)
public abstract class MixinTextRenderer {
    @ModifyVariable(method = "drawLayer(Ljava/lang/String;FFIZ)I", at = @At("HEAD"), argsOnly = true)
    private String keyz$protectDrawn(String text) {
        return NameProtect.protect(text);
    }

    @ModifyVariable(method = "getStringWidth", at = @At("HEAD"), argsOnly = true)
    private String keyz$protectMeasured(String text) {
        return NameProtect.protect(text);
    }
}
