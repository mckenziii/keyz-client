package free.minced.modules.impl.combat;

import free.minced.compat.Compat;

import free.minced.events.Event;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.mixin.accesors.IExplosionS2CPacket;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.systems.setting.impl.ModeSetting;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

@ModuleDescriptor(name = "Velocity", category = ModuleCategory.COMBAT)
public class Velocity extends Module {

    private boolean doJump, failJump, skip, flag;
    private int grimTicks, ccCooldown;
    private final ModeSetting mode = new ModeSetting("Mode", this, "Cancel", "Cancel", "Grim");

    private static int getHurtTime(net.minecraft.world.entity.LivingEntity e) {
        return e.hurtTime;
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof PacketEvent.Receive e) {
            if (IHolder.fullNullCheck()) return;

            if (mc.player != null && (mc.player.isInWater() || mc.player.isUnderWater() || mc.player.isInLava()) /*&& pauseInWater.getValue()*/)
                return;

            if (mc.player != null && mc.player.isOnFire() && /*fire.getValue() &&*/ (getHurtTime(mc.player) > 0)) {
                return;
            }

            if (ccCooldown > 0) {
                ccCooldown--;
                return;
            }

            if (e.getPacket() instanceof ClientboundEntityEventPacket pac
                    && pac.getEventId() == 31
                    && pac.getEntity(mc.level) instanceof FishingHook fishHook
                /*&& fishingHook.getValue()*/) {
                if (fishHook.getHookedIn() == mc.player) {
                    e.setCancel(true);
                }
            }

            // MAIN VELOCITY
            if (e.getPacket() instanceof ClientboundSetEntityMotionPacket pac) {
                if (Compat.motionEntityId(pac) == mc.player.getId()) {
                    if (mode.is("Cancel")) {
                        e.setCancel(true);
                    } else if (mode.is("Grim")) {
                        e.setCancel(true);
                        flag = true;
                    }
                }
            }

            if (e.getPacket() instanceof ClientboundExplodePacket explosion /*&& explosions.getValue()*/) {


                //? if >=1.21.2 {
                ((IExplosionS2CPacket)(Object) explosion).setPlayerKnockback(Optional.of(Vec3.ZERO));
                //?} else {
                /*IExplosionS2CPacket knockback = (IExplosionS2CPacket) (Object) explosion;
                knockback.setKnockbackX(0.0F);
                knockback.setKnockbackY(0.0F);
                knockback.setKnockbackZ(0.0F);
                *///?}
                if (mode.is("Grim")) {
                    flag = true;
                }
            }

            if (e.getPacket() instanceof ClientboundPlayerPositionPacket) { // flag anticheat
                if (mode.is("Grim")) {
                    ccCooldown = 5;
                }
            }
        } else if (event instanceof UpdatePlayerEvent) {
            if (mc.player != null && (mc.player.isInWater() || mc.player.isUnderWater()) /*&& pauseInWater.getValue()*/)
                return;

            if (mode.is("Grim")) {
                if (flag) {
                    if (ccCooldown <= 0) {
                        IHolder.sendPacket(Compat.movePosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot(), mc.player.onGround(), false));
                        IHolder.sendPacket(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ()), Direction.DOWN));
                    }
                    flag = false;
                }
            }
        }
    }
}
