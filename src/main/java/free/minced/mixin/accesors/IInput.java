package free.minced.mixin.accesors;

//? if >=1.21.2 {
import net.minecraft.client.player.ClientInput;
//?} else
/*import net.minecraft.client.player.Input;*/
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >=1.21.2 {
@Mixin(ClientInput.class)
//?} else
/*@Mixin(Input.class)*/
public interface IInput {
    // before 1.21.5 the movement is two public fields (InputCompat sets them directly)
    //? if >=1.21.5 {
    @Accessor("moveVector")
    void setMovementVector(Vec2 movementVector);
    //?}
}
