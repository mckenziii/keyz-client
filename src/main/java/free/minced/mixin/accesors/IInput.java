package free.minced.mixin.accesors;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientInput.class)
public interface IInput {
    // before 1.21.5 the movement is two public fields (InputCompat sets them directly)
    //? if >=1.21.5 {
    @Accessor("moveVector")
    void setMovementVector(Vec2 movementVector);
    //?}
}
