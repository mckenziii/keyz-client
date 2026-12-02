
package free.minced.mixin;

import com.mojang.authlib.GameProfile;
import free.minced.Minced;
import free.minced.modules.impl.combat.BackTrack;
import free.minced.primary.chat.ChatHandler;
import free.minced.systems.helpers.IEntityLiving;
import free.minced.systems.helpers.IOtherClientPlayerEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import static free.minced.primary.IHolder.mc;

@Mixin(RemotePlayer.class)
public class MixinOtherClientPlayerEntity extends AbstractClientPlayer implements IOtherClientPlayerEntity {
    @Unique
    private double backUpX, backUpY, backUpZ;

    public MixinOtherClientPlayerEntity(ClientLevel world, GameProfile profile) {
        super(world, profile);
    }

    public void backTrackEntity() {

        backUpX = getX();
        backUpY = getY();
        backUpZ = getZ();

        if (Minced.getInstance().getModuleHandler().get(BackTrack.class).isEnabled()) {
            if (mc.player != null) {
                for (BackTrack.Position position : ((IEntityLiving) this).getBackTrack()) {
                    Vec3 pos = position.getPos();
                    setPos(pos.x, pos.y, pos.z);
                }
            }
        }
    }

    public void resolve() {


        backUpX = getX();
        backUpY = getY();
        backUpZ = getZ();

        if (!Minced.getInstance().getModuleHandler().get(BackTrack.class).isEnabled()) {
            Vec3 from = new Vec3(((IEntityLiving) this).getPrevServerX(), ((IEntityLiving) this).getPrevServerY(), ((IEntityLiving) this).getPrevServerZ());
            Vec3 to = new Vec3(getX(), getY(), getZ());

            if (mc.player != null && mc.player.distanceToSqr(from) > mc.player.distanceToSqr(to)) {
                setPos(to.x, to.y, to.z);
            }
        }

    }

    public void releaseResolver() {
        if (backUpY != -999) {
            setPos(backUpX, backUpY, backUpZ);
            backUpY = -999;
        }
    }
}