package free.minced.mixin.misc;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * FreeCam: sets the camera entity without setCameraEntity(), which also resets the game's post-processing shader
 * (the hooks switch it to you and back several times a frame).
 */
@Mixin(MinecraftClient.class)
public interface MinecraftClientCameraAccessor {
    @Accessor("cameraEntity")
    void setKeyzCameraEntity(Entity entity);
}
