package free.minced.modules.impl.combat;

import free.minced.compat.Effects;

import free.minced.compat.Compat;


import free.minced.events.Event;
import free.minced.events.impl.player.EventAfterRotate;
import free.minced.events.impl.player.EventPostSync;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.primary.game.KeyPresser;
import free.minced.primary.time.TimerHandler;
import free.minced.systems.setting.impl.BooleanSetting;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
//? if >=1.12 {
import net.minecraft.util.Hand;
//?}

@ModuleDescriptor(name = "AutoPotion", category = ModuleCategory.COMBAT)

public class AutoPotion extends Module {
    // тут пиздец коду)) зато заработал
    private final BooleanSetting autoOff = new BooleanSetting("Auto Off", this, true);
    private final BooleanSetting keyPresses = new BooleanSetting("Key Presses", this, true);

    public final TimerHandler timer = new TimerHandler();
    private boolean spoofed = false;
    float rotprev;

    private int findPotionSlot(int id) {
        for (int i = 0; i < 9; ++i) {
            ItemStack stack = mc.player.getInventory().getStack(i);

            if (CombatCompat.isSplashPotion(stack)) {
                for (StatusEffectInstance effect1 : free.minced.compat.Compat.potionEffects(stack)) {
                    Object id2 = null; // the effect (a registry holder from 1.20.5)

                    switch (id) {
                        case 5 -> id2 = Effects.STRENGTH;
                        case 1 -> id2 = Effects.SPEED;
                        case 12 -> id2 = Effects.FIRE_RESISTANCE;
                    }

                    if (effect1.getEffectType() == id2) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }

    private boolean canBuff(StatusEffect effect, int id) {
        if (CombatCompat.hasEffect(mc.player, effect)) return false; // Если зелье уже забафанно, то скипаем

        int slot = findPotionSlot(id); // Ищем слот с зельем

        return slot != -1; // Если слот не найден скипаем
// Если всё заебись то возвращаем true
    }

    private boolean canBuff() {
        return (canBuff(Effects.STRENGTH, 5) || canBuff(Effects.SPEED, 1) || canBuff(Effects.FIRE_RESISTANCE, 12)) && mc.player.isOnGround() && timer.passed(1000);
    }


    @Override
    public void onEvent(Event e) {
        if (keyPresses.isEnabled()) {
            if (e instanceof EventPostSync) throwWithKeys();
            return;
        }
        if (e instanceof EventAfterRotate eventAfterRotate) {

            if ( shouldThrow() ) {
                rotprev = mc.player.getPitch();
                mc.player.setPitch(90);
                spoofed = true;
            }
        }
        if (e instanceof EventPostSync) {


            if (shouldThrow() && spoofed) {

                handlePotion(Effects.STRENGTH, 5); // сила
                handlePotion(Effects.SPEED, 1); // скорость
                handlePotion(Effects.FIRE_RESISTANCE, 12); // огнестойкость

                IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));
                mc.player.setPitch(rotprev);
                timer.reset();
                spoofed = false;
                if (this.autoOff.isEnabled()) this.toggle();
            }
        }
    }

    /** One step per potion (its hotbar key + use, aimed straight down), then the old slot's key. */
    private void throwWithKeys() {
        if (!KeyPresser.canPress() || KeyPresser.isBusy() || mc.player.isUsingItem() || !shouldThrow()) return;

        List<Integer> slots = new ArrayList<>();
        addPotionSlot(slots, Effects.STRENGTH, 5);
        addPotionSlot(slots, Effects.SPEED, 1);
        addPotionSlot(slots, Effects.FIRE_RESISTANCE, 12);
        if (slots.isEmpty()) return;

        int prevSlot = Compat.selectedSlot(mc.player.getInventory());
        List<Runnable> steps = new ArrayList<>();
        for (int slot : slots) {
            steps.add(() -> {
                KeyPresser.selectHotbar(slot);
                KeyPresser.pressUse(mc.player.getYaw(), 90.0f);
            });
        }
        steps.add(() -> KeyPresser.selectHotbar(prevSlot));
        KeyPresser.sequence(steps.toArray(new Runnable[0]));

        timer.reset();
        if (this.autoOff.isEnabled()) this.toggle();
    }

    private void addPotionSlot(List<Integer> slots, StatusEffect effect, int id) {
        if (CombatCompat.hasEffect(mc.player, effect)) return;
        int slot = findPotionSlot(id);
        if (slot != -1 && !slots.contains(slot)) slots.add(slot);
    }

    private boolean shouldThrow() {
        return (canBuff() && mc.world.getBlockState(mc.player.getBlockPos().add(0, -1, 0)).getBlock() != Blocks.AIR);
    }

    private void handlePotion(StatusEffect effect, int id) {
        if (CombatCompat.hasEffect(mc.player, effect)) return; // Если зелье уже забафанно, то скипаем

        int slot = findPotionSlot(id); // Ищем слот с зельем

        if (slot == -1) return; // Если слот не найден скипаем

        IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(slot));

        //? if >=1.12 {
        IHolder.sendSequencedPacket(id2 -> free.minced.compat.Compat.useItemPacket(Hand.MAIN_HAND, id2, mc.player.getYaw(), mc.player.getPitch()));
        //?} else
        /*IHolder.sendPacket(free.minced.compat.Compat.useItemPacket(mc.player.getInventory().getStack(slot)));*/
    }
}

