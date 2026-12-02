package free.minced.mixin;

import free.minced.events.EventCollects;
import free.minced.events.impl.mobility.EventMove;
import free.minced.events.impl.player.EventAfterRotate;
import free.minced.events.impl.player.EventPostSync;
import free.minced.events.impl.player.EventSprint;
import free.minced.events.impl.player.EventSync;
import free.minced.events.impl.player.TickEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.mixin.accesors.IClientPlayerEntity;
import free.minced.primary.IHolder;
import free.minced.systems.SharedClass;
import free.minced.systems.rotations.Rotations;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.12 {
import net.minecraft.entity.MovementType;
//?}

/** The local player's tick, movement and movement-packet events. */
@Mixin(ClientPlayerEntity.class)
public abstract class MixinClientPlayerEntity {
    @Unique
    private boolean keyz$preSprintState;
    @Unique
    private Runnable keyz$postAction;
    @Unique
    private boolean keyz$moving;

    @Unique
    private ClientPlayerEntity keyz$self() {
        return (ClientPlayerEntity) (Object) this;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void keyz$tickHead(CallbackInfo ci) {
        if (IHolder.mc.player != null && IHolder.mc.world != null) {
            EventCollects.call(new UpdatePlayerEvent());
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;tick()V", shift = At.Shift.BEFORE))
    private void keyz$beforeSuperTick(CallbackInfo ci) {
        if (IHolder.mc.player != null && IHolder.mc.world != null) {
            EventCollects.call(new TickEvent());
        }
    }

    @Inject(method = "sendMovementPackets", at = @At("HEAD"), cancellable = true)
    private void keyz$syncPre(CallbackInfo ci) {
        if (IHolder.fullNullCheck()) return;
        ClientPlayerEntity self = keyz$self();
        IClientPlayerEntity access = (IClientPlayerEntity) self;
        Rotations.onSendMovementPacketsPre();
        EventSync event = new EventSync(self.getYaw(), self.getPitch());
        EventCollects.call(event);
        SharedClass.onEventSync(event);
        keyz$postAction = event.getPostAction();
        EventSprint sprint = new EventSprint(self.isSprinting());
        EventCollects.call(sprint);
        EventCollects.call(new EventAfterRotate());
        if (sprint.getSprintState() != access.getLastSprinting()) {
            IHolder.sendPacket(new ClientCommandC2SPacket(self, sprint.getSprintState() ? ClientCommandC2SPacket.Mode.START_SPRINTING : ClientCommandC2SPacket.Mode.STOP_SPRINTING));
            access.setLastSprinting(sprint.getSprintState());
        }
        keyz$preSprintState = access.getLastSprinting();
        SharedClass.lockSprint = true;
        if (event.isCancel()) ci.cancel();
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void keyz$syncPost(CallbackInfo ci) {
        if (IHolder.fullNullCheck()) return;
        ((IClientPlayerEntity) keyz$self()).setLastSprinting(keyz$preSprintState);
        SharedClass.lockSprint = false;
        EventCollects.call(new EventPostSync());
        if (keyz$postAction != null) {
            keyz$postAction.run();
            keyz$postAction = null;
        }
        Rotations.onSendMovementPacketsPost();
    }

    //? if >=1.12 {
    /** EventMove: modules may change this tick's movement (cancelling the event means "use my values"). */
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void keyz$move(MovementType type, double x, double y, double z, CallbackInfo ci) {
        if (keyz$moving || IHolder.mc.player != (Object) this) return;
        EventMove event = new EventMove(x, y, z);
        EventCollects.call(event);
        if (event.isCancel()) {
            keyz$moving = true;
            try {
                keyz$self().move(type, event.getX(), event.getY(), event.getZ());
            } finally {
                keyz$moving = false;
            }
            ci.cancel();
        }
    }
    //?}
}
