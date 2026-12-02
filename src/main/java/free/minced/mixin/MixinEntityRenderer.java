package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.render.FullBright;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SuppressWarnings({"ALL", "GrazieInspection"})
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer<T extends Entity> {

    /**
     * Colour of the PlayerESP / MobESP glow outline (otherwise the entity's team colour, as vanilla). From 1.21.9 the
     * render state picks it up here; before, LevelRenderer reads it while drawing (MixinWorldRenderer).
     */
    //? if >=1.21.9 {
    @org.spongepowered.asm.mixin.injection.Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
    private int espOutlineColor(Entity entity) {
        int color = free.minced.modules.impl.render.EspGlow.color(entity);
        return color != -1 ? color : entity.getTeamColor();
    }
    //?}

    @Inject(method = "getSkyLightLevel", at = @At("RETURN"), cancellable = true)
    private void onGetSkyLight(CallbackInfoReturnable<Integer> cir) {
        if (Minced.getInstance().getModuleHandler().get(FullBright.class).isEnabled())
            cir.setReturnValue(Minced.getInstance().getModuleHandler().get(FullBright.class).brightness.getValue().intValue());
    }
}
