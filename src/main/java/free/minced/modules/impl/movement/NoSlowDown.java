package free.minced.modules.impl.movement;

import free.minced.compat.Compat;


import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import free.minced.events.Event;
import free.minced.events.impl.input.EventKeyboardInput;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.framework.render.InputCompat;
import free.minced.primary.IHolder;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;

@ModuleDescriptor(name = "NoSlowDown", category = ModuleCategory.MOVEMENT)

public class NoSlowDown extends Module {

    public final ModeSetting mode = new ModeSetting("Mode", this, "Grim", "Cancel", "Grim", "Matrix", "Matrix2");
    private final BooleanSetting dobulepacket = new BooleanSetting("Double Packet", this, true, () -> !mode.is("Grim"));

    public final NumberSetting speedGrimMatrix = new
            NumberSetting("Speed", this, 1, 1, 2, 1, () -> !mode.is("Matrix2"));

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventKeyboardInput e) {
            if (mc.player.isUsingItem() && !mc.player.isHandsBusy() && !mc.player.isFallFlying()) {
                if (mode.is("Matrix")) {
                    InputCompat.setMovementY(InputCompat.getMovementY() / 0.2f);
                    InputCompat.setMovementX(InputCompat.getMovementX() / 0.2f);
                    if (mc.player.onGround()) {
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
                    if (mc.player.getTicksUsingItem() <= 1) return;


                    if (mc.player.onGround()) {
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
        if (event instanceof UpdatePlayerEvent e) {
            if (mc.player.isUsingItem() && !mc.player.isHandsBusy() && !mc.player.isFallFlying()) {
                if (mode.is("Grim")) {
                    if (mc.player.getUsedItemHand() == InteractionHand.OFF_HAND) {
                        IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory()) % 8 + 1));
                        if (dobulepacket.isEnabled()) {
                            IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory()) % 7 + 2));
                        }
                        IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory())));
                    } else if ((mc.player.getTicksUsingItem() <= 3 || mc.player.tickCount % 2 == 0)) {
                        IHolder.sendSequencedPacket(id -> free.minced.compat.Compat.useItemPacket(InteractionHand.OFF_HAND, id, mc.player.getYRot(), mc.player.getXRot()));
                    }
                }
            }
        }
    }


    public boolean canNoSlow() {
        if (mode.is("Cancel")) return true;

        if (mode.is("Matrix") || mode.is("Matrix2")) return false;

        return (mc.player.getOffhandItem().get(DataComponents.FOOD) == null && mc.player.getOffhandItem().getItem() != Items.SHIELD)
                || (!mode.is("Grim")) || mc.player.getUsedItemHand() != InteractionHand.MAIN_HAND;
    }
}
