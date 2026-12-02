package free.minced.mixin.render;

import free.minced.modules.impl.render.EspGlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.12 {
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
//?} else {
/*import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
*///?}

/**
 * Colour of the PlayerESP / MobESP glow outline (otherwise the team colour, as vanilla): 1.12.2 asks the entity
 * renderer for it (getTeamColor); 1.8.9's living entity renderer sets it on OpenGL itself while outlining.
 */
//? if >=1.12 {
@Mixin(EntityRenderer.class)
//?} else
/*@Mixin(LivingEntityRenderer.class)*/
public abstract class MixinEntityRendererGlow {

    //? if >=1.12 {
    @Inject(method = "method_12454", at = @At("HEAD"), cancellable = true)
    private void keyz$espOutlineColor(Entity entity, CallbackInfoReturnable<Integer> cir) {
        int color = EspGlow.color(entity);
        if (color != -1) cir.setReturnValue(color);
    }
    //?} else {
    /*@Inject(method = "method_10257", at = @At("HEAD"), cancellable = true)
    private void keyz$espOutlineColor(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        int color = EspGlow.color(entity);
        if (color == -1) return;
        // as vanilla's team colour setup, with the ESP colour
        GlStateManager.disableLighting();
        GlStateManager.activeTexture(GLX.textureUnit);
        GlStateManager.color((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
        GlStateManager.disableTexture();
        GlStateManager.activeTexture(GLX.lightmapTextureUnit);
        GlStateManager.disableTexture();
        GlStateManager.activeTexture(GLX.textureUnit);
        cir.setReturnValue(true);
    }
    *///?}
}
