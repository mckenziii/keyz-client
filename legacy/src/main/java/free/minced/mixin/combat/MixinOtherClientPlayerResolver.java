package free.minced.mixin.combat;

import free.minced.modules.impl.combat.BackTrack;
import free.minced.systems.helpers.IEntityLiving;
import free.minced.systems.helpers.IOtherClientPlayerEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.OtherClientPlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * AttackAura's Resolver (and BackTrack's rewind) for other players: around the aura's work in a tick a player's
 * position is saved, possibly moved, and put back. Ported as it was on modern Minecraft, where the resolver's move
 * goes to the position the player already has (so it leaves them in place).
 */
@Mixin(OtherClientPlayerEntity.class)
public abstract class MixinOtherClientPlayerResolver implements IOtherClientPlayerEntity {
    @Unique
    private double keyz$backUpX, keyz$backUpY = -999, keyz$backUpZ;

    @Unique
    private Entity keyz$self() {
        return (Entity) (Object) this;
    }

    @Override
    public void backTrackEntity() {
        Entity self = keyz$self();
        keyz$backUpX = self.x;
        keyz$backUpY = self.y;
        keyz$backUpZ = self.z;

        if (BackTrack.active() && MinecraftClient.getInstance().player != null) {
            for (BackTrack.Position position : ((IEntityLiving) this).getBackTrack()) {
                Vec3d pos = position.getPos();
                self.updatePosition(pos.x, pos.y, pos.z);
            }
        }
    }

    @Override
    public void resolve() {
        Entity self = keyz$self();
        keyz$backUpX = self.x;
        keyz$backUpY = self.y;
        keyz$backUpZ = self.z;

        if (!BackTrack.active()) {
            IEntityLiving living = (IEntityLiving) this;
            Entity player = MinecraftClient.getInstance().player;
            if (player != null && player.squaredDistanceTo(living.getPrevServerX(), living.getPrevServerY(), living.getPrevServerZ()) > player.squaredDistanceTo(self.x, self.y, self.z)) {
                self.updatePosition(self.x, self.y, self.z);
            }
        }
    }

    @Override
    public void releaseResolver() {
        if (keyz$backUpY != -999) {
            keyz$self().updatePosition(keyz$backUpX, keyz$backUpY, keyz$backUpZ);
            keyz$backUpY = -999;
        }
    }
}
