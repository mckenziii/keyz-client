package free.minced.mixin.accesors;

import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ClientPlayerEntity.class)
public interface IClientPlayerEntity {
    @Invoker("sendMovementPackets")
    void iSendMovementPackets();

    @Accessor("lastSprinting")
    boolean getLastSprinting();

    @Accessor("lastSprinting")
    void setLastSprinting(boolean sprinting);

    @Accessor("lastYaw")
    float getLastYaw();

    @Accessor("lastPitch")
    float getLastPitch();
}
