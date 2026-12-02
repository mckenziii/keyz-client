package free.minced.mixin;

import com.mojang.authlib.GameProfile;
import free.minced.systems.rotations.Rotations;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventMove;
import free.minced.events.impl.player.*;
import free.minced.modules.impl.misc.NoPush;
import free.minced.modules.impl.movement.NoSlowDown;
import free.minced.systems.SharedClass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static free.minced.primary.IHolder.fullNullCheck;
import static free.minced.primary.IHolder.mc;

@Mixin(value = LocalPlayer.class)
public abstract class MixinClientPlayerEntity extends AbstractClientPlayer {
    @Unique
    boolean pre_sprint_state = false;
    @Unique
    private final boolean updateLock = false;
    @Unique
    private Runnable postAction;

    @Shadow
    protected abstract void sendPosition();

    public MixinClientPlayerEntity(ClientLevel world, GameProfile profile) {
        super(world, profile);
    }


    @Inject(method = "tick", at = @At("HEAD"))
    public void tickHook(CallbackInfo info) {
        if (mc.player != null && mc.level != null) {
            EventCollects.call(new UpdatePlayerEvent());
        }
    }



    // 1.21.11 checks item use in applyMovementSpeedFactors (slowdown) and isBlockedFromSprinting (sprint stop)
    //? if >=1.21.11 {
    @Redirect(method = {"modifyInput", "isSlowDueToUsingItem"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    //?} else if >=1.21.5 {
    /*@Redirect(method = {"modifyInput", "canStartSprinting", "aiStep"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    *///?} else
    /*@Redirect(method = {"canStartSprinting", "aiStep"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))*/
    private boolean tickMovementHook(LocalPlayer player) {
        if (Minced.getInstance().getModuleHandler().get(NoSlowDown.class).isEnabled() && Minced.getInstance().getModuleHandler().get(NoSlowDown.class).canNoSlow())
            return false;
        return player.isUsingItem();
    }

    @Inject(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"), cancellable = true)
    public void onMoveHook(MoverType movementType, Vec3 movement, CallbackInfo ci) {
        EventMove event = new EventMove(movement.x, movement.y, movement.z);
        EventCollects.call(event);
        if (event.isCancel()) {
            super.move(movementType, new Vec3(event.getX(), event.getY(), event.getZ()));
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;tick()V", shift = At.Shift.BEFORE))
    public void tick(CallbackInfo callbackInfo) {
        if (mc.player != null && mc.level != null) {
            EventCollects.call(new TickEvent());
        }
    }

    // 1.21.2-1.21.4 count the player's fall only on the server; free.minced.compat.FallDistance counts it here
    //? if <1.21.5 {
    /*@Inject(method = "tick", at = @At("TAIL"))
    private void countFall(CallbackInfo ci) {
        free.minced.compat.FallDistance.update((LocalPlayer) (Object) this);
    }
    *///?}


    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void onPushOutOfBlocksHook(double x, double d, CallbackInfo info) {
        if (Minced.getInstance().getModuleHandler().get(NoPush.class).isEnabled() &&
                Minced.getInstance().getModuleHandler().get(NoPush.class).getRemoveFrom().get("Blocks").isEnabled()) {
            info.cancel();
        }
    }

    @Inject(method = "sendPosition", at = @At("RETURN"), cancellable = true)
    private void sendMovementPacketsPostHook(CallbackInfo info) {
        if (fullNullCheck()) return;
        mc.player.wasSprinting = pre_sprint_state;
        SharedClass.lockSprint = false;
        EventPostSync event = new EventPostSync();
        EventCollects.call(event);

        if (postAction != null) {
            postAction.run();
            postAction = null;
        }
        if (event.isCancel())
            info.cancel();
    }

    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void sendMovementPacketsHook(CallbackInfo info) {
        if (fullNullCheck()) return;
        Rotations.onSendMovementPacketsPre();


        EventSync event = new EventSync(getYRot(), getXRot());
        EventCollects.call(event);
        SharedClass.onEventSync(event);
        postAction = event.getPostAction();
        EventSprint e = new EventSprint(isSprinting());
        EventCollects.call(e);
        EventCollects.call(new EventAfterRotate());
        if (e.getSprintState() != mc.player.wasSprinting) {
            if (e.getSprintState())
                free.minced.primary.IHolder.sendPacket(new ServerboundPlayerCommandPacket(this, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
            else
                free.minced.primary.IHolder.sendPacket(new ServerboundPlayerCommandPacket(this, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));

            mc.player.wasSprinting = e.getSprintState();
        }
        pre_sprint_state = mc.player.wasSprinting;
        SharedClass.lockSprint = true;

        if (event.isCancel()) info.cancel();
    }

    // While riding: right before the rotation packet is built (26.3 sends the movement packets from sendChanges). (sendPacket ordinal 0 is the input packet in
    // 1.21.11, sent only when keys change, so queued rotations piled up and later snapped the camera.)
    //? if >=26.3 {
    /*@Inject(method = "sendChanges", at = @At(value = "NEW", target = "net/minecraft/network/protocol/game/ServerboundMovePlayerPacket$Rot"))
    *///?} else
    @Inject(method = "tick", at = @At(value = "NEW", target = "net/minecraft/network/protocol/game/ServerboundMovePlayerPacket$Rot"))
    private void onTickHasVehicleBeforeSendPackets(CallbackInfo info) {
        Rotations.onSendMovementPacketsPre();
    }

    @Inject(method = "sendPosition", at = @At("TAIL"))
    private void onSendMovementPacketsTail(CallbackInfo info) {
        Rotations.onSendMovementPacketsPost();
    }

    // While riding: right after the rotation packet is sent, i.e. just before getRootVehicle(). (Anchored on
    // getRootVehicle rather than sendPacket, which NeoForge's mappings rename, so the hook works on every loader.)
    //? if >=26.3 {
    /*@Inject(method = "sendChanges", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getRootVehicle()Lnet/minecraft/world/entity/Entity;"))
    *///?} else
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getRootVehicle()Lnet/minecraft/world/entity/Entity;"))
    private void onTickHasVehicleAfterSendPackets(CallbackInfo info) {
        Rotations.onSendMovementPacketsPost();
    }

    // ---- Crystal PvP: silent rotations of the modules ported from Respect (AnchorMacro / SafeAnchor)

    @Inject(method = "tick", at = @At("HEAD"))
    private void crystalRotationStart(CallbackInfo ci) {
        free.minced.crystal.rotation.RotationHandler.startTick();
        free.minced.crystal.rotation.RotationHandler.setOriginal(this.getYRot(), this.getXRot());
    }

    @Inject(method = "sendPosition", at = @At("RETURN"))
    private void crystalRotationEnd(CallbackInfo ci) {
        if (free.minced.crystal.rotation.RotationHandler.isSilentActive()) {
            this.yHeadRot = free.minced.crystal.rotation.RotationHandler.getRenderYaw();
            this.yBodyRot = free.minced.crystal.rotation.RotationHandler.getRenderYaw();
        }
        free.minced.crystal.rotation.RotationHandler.endTick();
    }
}
