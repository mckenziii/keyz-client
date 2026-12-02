package free.minced.mixin.accesors;

import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ExplosionS2CPacket.class)
public interface IExplosionS2CPacket {
    @Accessor("playerVelocityX")
    void setKnockbackX(float x);

    @Accessor("playerVelocityY")
    void setKnockbackY(float y);

    @Accessor("playerVelocityZ")
    void setKnockbackZ(float z);
}
