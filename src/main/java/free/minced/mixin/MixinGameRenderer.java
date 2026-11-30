package free.minced.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import free.minced.Minced;
import free.minced.modules.impl.render.NoRender;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import free.minced.events.EventCollects;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.render.shaders.GlProgram;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.resource.ResourceFactory;

@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer {
    @Shadow
    public abstract void render(RenderTickCounter tickCounter, boolean tick);

    @Inject(method = "preloadPrograms", at = @At("TAIL"))
    void loadAllTheShaders(ResourceFactory factory, CallbackInfo ci) {
        try {
            java.lang.reflect.Method getShaderLoader = MinecraftClient.class.getMethod("getShaderLoader");
            Object shaderLoader = getShaderLoader.invoke(MinecraftClient.getInstance());
            java.lang.reflect.Method preload = shaderLoader.getClass().getMethod("preload", ResourceFactory.class, java.util.Collection.class);
            preload.invoke(shaderLoader, factory, java.util.List.of(GlProgram.getProgramKeys()));
        } catch (Exception e) {
            System.err.println("Failed to preload KeYZ Client shaders: " + e.getMessage());
        }
    }

    @Inject(at = @At("TAIL"), method = "renderWorld")
    void render3dHook(RenderTickCounter tickCounter, CallbackInfo ci) {
        MatrixStack matrix = new MatrixStack();
        float tickDelta = tickCounter.getTickProgress(false);
        try {
            java.lang.reflect.Method getProj = RenderSystem.class.getMethod("getProjectionMatrix");
            Object projMat = getProj.invoke(null);
            java.lang.reflect.Method getMod = RenderSystem.class.getMethod("getModelViewMatrix");
            Object modMat = getMod.invoke(null);
            DrawHandler.lastProjMat.getClass().getMethod("set", projMat.getClass()).invoke(DrawHandler.lastProjMat, projMat);
            DrawHandler.lastModMat.getClass().getMethod("set", modMat.getClass()).invoke(DrawHandler.lastModMat, modMat);
        } catch (Throwable ignored) {
        }
        DrawHandler.lastWorldSpaceMatrix.set(matrix.peek().getPositionMatrix());
        EventCollects.call(new Render3DEvent(matrix, tickDelta));
        DrawHandler.onRender3D(matrix);

    }
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void removeHurtCam(MatrixStack matrices, float delta, CallbackInfo ci) {
        NoRender noRender = Minced.getInstance().getModuleHandler().get(NoRender.class);

        if (noRender.canRemoveHurtCam()) {
            ci.cancel();
        }
    }
}
