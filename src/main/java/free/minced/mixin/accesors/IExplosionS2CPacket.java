package free.minced.mixin.accesors;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.Optional;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.world.phys.Vec3;

@Mixin(ClientboundExplodePacket.class)
public interface IExplosionS2CPacket {
    // the player's knockback is one optional vector from 1.21.2, three floats before
    //? if >=1.21.2 {
    @Mutable
    @Accessor("playerKnockback")
    void setPlayerKnockback(Optional<Vec3> playerKnockback);

    @Accessor("playerKnockback")
    Optional<Vec3> getPlayerKnockback();
    //?} else {
    /*@Mutable
    @Accessor("knockbackX")
    void setKnockbackX(float x);

    @Mutable
    @Accessor("knockbackY")
    void setKnockbackY(float y);

    @Mutable
    @Accessor("knockbackZ")
    void setKnockbackZ(float z);
    *///?}
}
