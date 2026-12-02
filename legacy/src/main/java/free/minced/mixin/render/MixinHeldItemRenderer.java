package free.minced.mixin.render;

import free.minced.modules.impl.render.RenderHooks;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.12 {
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
//?} else {
/*import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
*///?}

/**
 * First-person hooks: SwingAnimations / ViewModel draw the held item themselves, and NoRender removes the
 * in-wall (block), underwater and fire overlays.
 */
@Mixin(HeldItemRenderer.class)
public abstract class MixinHeldItemRenderer {

    //? if >=1.12 {
    /** One hand's item (vanilla's renderItemInFirstPerson). */
    @Inject(method = "method_12329", at = @At("HEAD"), cancellable = true)
    private void keyz$customFirstPerson(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress,
                                        ItemStack item, float equipProgress, CallbackInfo ci) {
        if (!RenderHooks.customFirstPerson(item)) return;
        ci.cancel();
        RenderHooks.swingAnimations().renderFirstPersonItem((HeldItemRenderer) (Object) this, player, tickDelta, pitch, hand,
                swingProgress, item, equipProgress);
    }

    @Inject(method = "method_9864", at = @At("HEAD"), cancellable = true)
    private void keyz$noBlockOverlay(CallbackInfo ci) {
        if (RenderHooks.noBlockOverlay()) ci.cancel();
    }

    @Inject(method = "method_14680", at = @At("HEAD"), cancellable = true)
    private void keyz$noFireOverlay(CallbackInfo ci) {
        if (RenderHooks.noFireOverlay()) ci.cancel();
    }
    //?} else {
    /*@Shadow @Final private MinecraftClient client;
    @Shadow private ItemStack mainHand;
    @Shadow private float equipProgress;
    @Shadow private float lastEquipProgress;

    @Shadow protected abstract void rotate(float pitch, float yaw);

    @Shadow protected abstract void applyPlayerLighting(AbstractClientPlayerEntity player);

    @Shadow protected abstract void applyPlayerRotation(ClientPlayerEntity player, float tickDelta);

    /^* The held item (1.8.9 has one hand): vanilla's camera and lighting setup, then KeYZ's pose and the item. ^/
    @Inject(method = "renderArmHoldingItem", at = @At("HEAD"), cancellable = true)
    private void keyz$customFirstPerson(float tickDelta, CallbackInfo ci) {
        if (!RenderHooks.customFirstPerson(this.mainHand)) return;
        ci.cancel();
        float equip = 1.0F - (this.lastEquipProgress + (this.equipProgress - this.lastEquipProgress) * tickDelta);
        AbstractClientPlayerEntity player = this.client.player;
        float swing = player.getHandSwingProgress(tickDelta);
        float pitch = player.prevPitch + (player.pitch - player.prevPitch) * tickDelta;
        float yaw = player.prevYaw + (player.yaw - player.prevYaw) * tickDelta;
        this.rotate(pitch, yaw);
        this.applyPlayerLighting(player);
        this.applyPlayerRotation((ClientPlayerEntity) player, tickDelta);
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();
        RenderHooks.swingAnimations().renderFirstPersonItem189((HeldItemRenderer) (Object) this, player, tickDelta, swing, this.mainHand, equip);
        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        DiffuseLighting.disable();
    }

    @Inject(method = "renderInWallOverlay", at = @At("HEAD"), cancellable = true)
    private void keyz$noBlockOverlay(CallbackInfo ci) {
        if (RenderHooks.noBlockOverlay()) ci.cancel();
    }

    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
    private void keyz$noFireOverlay(CallbackInfo ci) {
        if (RenderHooks.noFireOverlay()) ci.cancel();
    }
    *///?}

    @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true)
    private void keyz$noWaterOverlay(CallbackInfo ci) {
        if (RenderHooks.noWaterOverlay()) ci.cancel();
    }
}
