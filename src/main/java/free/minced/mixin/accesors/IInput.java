package free.minced.mixin.accesors;

import net.minecraft.client.input.Input;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Input.class)
public interface IInput {
    @Accessor("movementVector")
    void setMovementVector(Vec2f movementVector);
}
