package free.minced.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
//? if <1.21.9 {
/*import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
*///?}

@Mixin(LevelRenderer.class)
public abstract class MixinWorldRenderer {
    // Colour of the PlayerESP / MobESP glow outline; from 1.21.9 this is in MixinEntityRenderer
    //? if >=1.21.2 <1.21.9 {
    /*@Redirect(method = "renderEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
    private int espOutlineColor(Entity entity) {
        int color = free.minced.modules.impl.render.EspGlow.color(entity);
        return color != -1 ? color : entity.getTeamColor();
    }
    *///?}
    //? if <1.21.2 {
    /*@Redirect(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
    private int espOutlineColor(Entity entity) {
        int color = free.minced.modules.impl.render.EspGlow.color(entity);
        return color != -1 ? color : entity.getTeamColor();
    }
    *///?}
}
