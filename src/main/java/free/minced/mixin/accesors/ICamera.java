package free.minced.mixin.accesors;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Camera.class)
public interface ICamera {
    @Accessor("position")
    Vec3 getPos();
}
