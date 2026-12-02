package free.minced.mixin.render;

import free.minced.modules.impl.render.EspGlow;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.12 {
import org.spongepowered.asm.mixin.injection.Redirect;
//?} else {
/*import com.mojang.blaze3d.platform.GlStateManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderEffect;
import net.minecraft.client.render.CameraView;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * PlayerESP / MobESP "Glow": Minecraft's glowing-effect outline (seen through walls) around the entities
 * {@link EspGlow} picks, in its colour (MixinEntityRendererGlow).
 * <p>
 * 1.12.2 outlines glowing entities itself, so the ESP entities just count as glowing there. 1.8.9 only has the
 * outline pass for spectators (outlining players while a key is held), so KeYZ runs that pass for the ESP entities
 * when vanilla's doesn't run, and draws the result over the world the way vanilla does.
 */
@Mixin(WorldRenderer.class)
public abstract class MixinWorldRendererGlow {

    //? if >=1.12 {
    @Redirect(method = "method_12337", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isGlowing()Z"))
    private boolean keyz$espGlow(Entity entity) {
        return entity.isGlowing() || EspGlow.color(entity) != -1;
    }
    //?} else {
    /*@Shadow @Final private MinecraftClient client;
    @Shadow @Final private EntityRenderDispatcher entityRenderDispatcher;
    @Shadow private ClientWorld world;
    @Shadow private Framebuffer entityOutlineFramebuffer;
    @Shadow private ShaderEffect entityOutlineShader;

    @Unique private boolean keyz$drewOutlines;

    @Shadow protected abstract boolean isEntityOutline();

    @Inject(method = "renderEntities", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=entities"))
    private void keyz$espOutlines(Entity cameraEntity, CameraView cameraView, float tickDelta, CallbackInfo ci) {
        this.keyz$drewOutlines = false;
        if (this.isEntityOutline() || this.entityOutlineFramebuffer == null || this.entityOutlineShader == null
                || this.client.player == null || this.world == null) return;

        List<Entity> outlined = new ArrayList<>();
        for (Entity entity : this.world.loadedEntities) {
            if (EspGlow.color(entity) == -1) continue;
            if (entity.ignoreCameraFrustum || cameraView.isBoxInFrustum(entity.getBoundingBox())) outlined.add(entity);
        }
        if (outlined.isEmpty()) return;

        // as vanilla's spectator outline pass
        GlStateManager.depthFunc(519);
        GlStateManager.disableFog();
        this.entityOutlineFramebuffer.clear();
        this.entityOutlineFramebuffer.bind(false);
        DiffuseLighting.disable();
        this.entityRenderDispatcher.method_10206(true);
        for (Entity entity : outlined) {
            this.entityRenderDispatcher.renderEntity(entity, tickDelta);
        }
        this.entityRenderDispatcher.method_10206(false);
        DiffuseLighting.enableNormally();
        GlStateManager.depthMask(false);
        this.entityOutlineShader.render(tickDelta);
        GlStateManager.enableLighting();
        GlStateManager.depthMask(true);
        this.client.getFramebuffer().bind(false);
        GlStateManager.enableFog();
        GlStateManager.enableBlend();
        GlStateManager.enableColorMaterial();
        GlStateManager.depthFunc(515);
        GlStateManager.enableDepthTest();
        GlStateManager.enableAlphaTest();
        this.keyz$drewOutlines = true;
    }

    @Inject(method = "drawEntityOutlineFramebuffer", at = @At("HEAD"), cancellable = true)
    private void keyz$drawEspOutlines(CallbackInfo ci) {
        if (!this.keyz$drewOutlines || this.isEntityOutline() || this.entityOutlineFramebuffer == null) return;
        this.keyz$drewOutlines = false;
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 0, 1);
        this.entityOutlineFramebuffer.drawInternal(this.client.width, this.client.height, false);
        GlStateManager.disableBlend();
        ci.cancel();
    }
    *///?}
}
