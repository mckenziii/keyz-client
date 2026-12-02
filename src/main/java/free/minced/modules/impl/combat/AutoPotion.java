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
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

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
            ItemStack stack = mc.player.getInventory().getItem(i);

            if (stack.getItem() == Items.SPLASH_POTION) {
                for (MobEffectInstance effect1 : free.minced.compat.Compat.potionEffects(stack)) {
                    Object id2 = null; // the effect (a registry holder from 1.20.5)

                    switch (id) {
                        case 5 -> id2 = Effects.STRENGTH;
                        case 1 -> id2 = Effects.SPEED;
                        case 12 -> id2 = MobEffects.FIRE_RESISTANCE;
                    }

                    if (effect1.getEffect() == id2) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }

    //? if >=1.20.5 {
    private boolean canBuff(Holder<MobEffect> effect, int id) {
    //?} else
    /*private boolean canBuff(MobEffect effect, int id) {*/
        if (mc.player.hasEffect(effect)) return false; // Если зелье уже забафанно, то скипаем

        int slot = findPotionSlot(id); // Ищем слот с зельем

        return slot != -1; // Если слот не найден скипаем
// Если всё заебись то возвращаем true
    }

    private boolean canBuff() {
        return (canBuff(Effects.STRENGTH, 5) || canBuff(Effects.SPEED, 1) || canBuff(MobEffects.FIRE_RESISTANCE, 12)) && mc.player.onGround() && timer.passed(1000);
    }


    @Override
    public void onEvent(Event e) {
        if (keyPresses.isEnabled()) {
            if (e instanceof EventPostSync) throwWithKeys();
            return;
        }
        if (e instanceof EventAfterRotate eventAfterRotate) {

            if ( shouldThrow() ) {
                rotprev = mc.player.getXRot();
                mc.player.setXRot(90);
                spoofed = true;
            }
        }
        if (e instanceof EventPostSync) {


            if (shouldThrow() && spoofed) {

                handlePotion(Effects.STRENGTH, 5); // сила
                handlePotion(Effects.SPEED, 1); // скорость
                handlePotion(MobEffects.FIRE_RESISTANCE, 12); // огнестойкость

                IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory())));
                mc.player.setXRot(rotprev);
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
        addPotionSlot(slots, MobEffects.FIRE_RESISTANCE, 12);
        if (slots.isEmpty()) return;

        int prevSlot = Compat.selectedSlot(mc.player.getInventory());
        List<Runnable> steps = new ArrayList<>();
        for (int slot : slots) {
            steps.add(() -> {
                KeyPresser.selectHotbar(slot);
                KeyPresser.pressUse(mc.player.getYRot(), 90.0f);
            });
        }
        steps.add(() -> KeyPresser.selectHotbar(prevSlot));
        KeyPresser.sequence(steps.toArray(new Runnable[0]));

        timer.reset();
        if (this.autoOff.isEnabled()) this.toggle();
    }

    //? if >=1.20.5 {
    private void addPotionSlot(List<Integer> slots, Holder<MobEffect> effect, int id) {
    //?} else
    /*private void addPotionSlot(List<Integer> slots, MobEffect effect, int id) {*/
        if (mc.player.hasEffect(effect)) return;
        int slot = findPotionSlot(id);
        if (slot != -1 && !slots.contains(slot)) slots.add(slot);
    }

    private boolean shouldThrow() {
        return (canBuff() && mc.level.getBlockState(mc.player.blockPosition().offset(0, -1, 0)).getBlock() != Blocks.AIR);
    }

    //? if >=1.20.5 {
    private void handlePotion(Holder<MobEffect> effect, int id) {
    //?} else
    /*private void handlePotion(MobEffect effect, int id) {*/
        if (mc.player.hasEffect(effect)) return; // Если зелье уже забафанно, то скипаем

        int slot = findPotionSlot(id); // Ищем слот с зельем

        if (slot == -1) return; // Если слот не найден скипаем

        IHolder.sendPacket(new ServerboundSetCarriedItemPacket(slot));

        IHolder.sendSequencedPacket(id2 -> free.minced.compat.Compat.useItemPacket(InteractionHand.MAIN_HAND, id2, mc.player.getYRot(), mc.player.getXRot()));
    }
}

