package free.minced.modules.impl.movement;

import free.minced.compat.Compat;


import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import free.minced.events.Event;
import free.minced.events.impl.input.EventKeyboardInput;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.framework.render.InputCompat;
import free.minced.modules.impl.combat.CombatCompat;
import free.minced.primary.IHolder;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
//? if >=1.12 {
import net.minecraft.util.Hand;
//?}

/**
 * No slowdown while using an item (eating, drinking, blocking, drawing a bow). The ClientPlayerEntity mixin in
 * free.minced.mixin.movement makes the game's movement code see "not using an item" when {@link #canNoSlow()}.
 */
@ModuleDescriptor(name = "NoSlowDown", category = ModuleCategory.MOVEMENT)

public class NoSlowDown extends Module {

    // Grim's bypass uses the offhand, which is 1.9+
    //? if >=1.12 {
    public final ModeSetting mode = new ModeSetting("Mode", this, "Grim", "Cancel", "Grim", "Matrix", "Matrix2");
    private final BooleanSetting dobulepacket = new BooleanSetting("Double Packet", this, true, () -> !mode.is("Grim"));
    //?} else
    /*public final ModeSetting mode = new ModeSetting("Mode", this, "Cancel", "Cancel", "Matrix", "Matrix2");*/

    public final NumberSetting speedGrimMatrix = new
            NumberSetting("Speed", this, 1, 1, 2, 1, () -> !mode.is("Matrix2"));

    private static NoSlowDown instance;

    public NoSlowDown() {
        instance = this;
    }

    /** Should the game's movement code ignore item use right now? (asked by the movement mixin) */
    public static boolean active() {
        NoSlowDown noSlow = instance;
        return noSlow != null && noSlow.isEnabled() && mc.player != null && noSlow.canNoSlow();
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventKeyboardInput e) {
            if (mc.player.isUsingItem() && !mc.player.hasVehicle() && !mc.player.isFallFlying()) {
                if (mode.is("Matrix")) {
                    InputCompat.setMovementY(InputCompat.getMovementY() / 0.2f);
                    InputCompat.setMovementX(InputCompat.getMovementX() / 0.2f);
                    if (mc.player.isOnGround()) {
                        if (InputCompat.getMovementY() != 0 && InputCompat.getMovementX() != 0) {
                            InputCompat.setMovementY(InputCompat.getMovementY() * 0.35f);
                            InputCompat.setMovementX(InputCompat.getMovementX() * 0.35f);
                        } else {
                            InputCompat.setMovementY(InputCompat.getMovementY() * 0.5f);
                            InputCompat.setMovementX(InputCompat.getMovementX() * 0.5f);
                        }
                    } else {
                        if (InputCompat.getMovementY() != 0 && InputCompat.getMovementX() != 0) {
                            InputCompat.setMovementY(InputCompat.getMovementY() * 0.47f);
                            InputCompat.setMovementX(InputCompat.getMovementX() * 0.47f);
                        } else {
                            InputCompat.setMovementY(InputCompat.getMovementY() * 0.67f);
                            InputCompat.setMovementX(InputCompat.getMovementX() * 0.67f);
                        }
                    }
                }

                if (mode.is("Matrix2")) {
                    if (mc.player.getItemUseTime() <= 1) return;


                    if (mc.player.isOnGround()) {
                        InputCompat.setMovementY(InputCompat.getMovementY() / 0.2f);
                        InputCompat.setMovementX(InputCompat.getMovementX() / 0.2f);

                        if (InputCompat.getMovementY() != 0 && InputCompat.getMovementX() != 0) {
                            InputCompat.setMovementY(InputCompat.getMovementY() * 0.55f);
                            InputCompat.setMovementX(InputCompat.getMovementX() * 0.55f);
                        } else {
                            InputCompat.setMovementY(speedGrimMatrix.getValue().intValue() == 1 ? InputCompat.getMovementY() * 0.75f : InputCompat.getMovementY() * 0.85f);
                            InputCompat.setMovementX(speedGrimMatrix.getValue().intValue() == 1 ? InputCompat.getMovementX() * 0.75f : InputCompat.getMovementX() * 0.85f);
                        }
                    }

                }

            }
        }
        //? if >=1.12 {
        if (event instanceof UpdatePlayerEvent e) {
            if (mc.player.isUsingItem() && !mc.player.hasVehicle() && !mc.player.isFallFlying()) {
                if (mode.is("Grim")) {
                    if (mc.player.getActiveHand() == Hand.OFF_HAND) {
                        IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory()) % 8 + 1));
                        if (dobulepacket.isEnabled()) {
                            IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory()) % 7 + 2));
                        }
                        IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));
                    } else if ((mc.player.getItemUseTime() <= 3 || mc.player.ticksAlive % 2 == 0)) {
                        IHolder.sendSequencedPacket(id -> free.minced.compat.Compat.useItemPacket(Hand.OFF_HAND, id, mc.player.getYaw(), mc.player.getPitch()));
                    }
                }
            }
        }
        //?}
    }


    public boolean canNoSlow() {
        if (mode.is("Cancel")) return true;

        if (mode.is("Matrix") || mode.is("Matrix2")) return false;

        //? if >=1.12 {
        return (!free.minced.compat.Compat.isFood(mc.player.getOffHandStack()) && !CombatCompat.isShield(mc.player.getOffHandStack()))
                || (!mode.is("Grim")) || mc.player.getActiveHand() != Hand.MAIN_HAND;
        //?} else
        /*return true;*/
    }
}
