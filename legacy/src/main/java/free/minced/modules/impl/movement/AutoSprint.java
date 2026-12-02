package free.minced.modules.impl.movement;

import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.primary.game.KeyPresser;
import free.minced.systems.setting.impl.BooleanSetting;

@ModuleDescriptor(name = "AutoSprint", category = ModuleCategory.MOVEMENT)
public class AutoSprint extends Module {

    public final BooleanSetting keepSprint = new BooleanSetting("Keep Sprint", this, false);
    public final BooleanSetting rageSprint = new BooleanSetting("Rage Sprint", this, true);
    public final BooleanSetting stopIfUsingItem = new BooleanSetting("Stop If Using Item", this, false, () -> !rageSprint.isEnabled());

    private static AutoSprint instance;

    public AutoSprint() {
        instance = this;
    }

    /** Keep Sprint: hitting doesn't stop your sprint or slow you (read by the PlayerEntity mixin in free.minced.mixin.movement). */
    public static boolean keepSprintActive() {
        AutoSprint autoSprint = instance;
        return autoSprint != null && autoSprint.isEnabled() && autoSprint.keepSprint.isEnabled();
    }

    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent event) {
            if (IHolder.fullNullCheck()) return;
            if (rageSprint.isEnabled()) {
                if (mc.player != null) {
                    mc.player.setSprinting(
                            mc.player.getHungerManager().getFoodLevel() > 6
                                    && !mc.player.horizontalCollision
                                    && !(mc.player.input.movementForward < 0)
                                    && !mc.player.isSneaking()
                                    && (!mc.player.isUsingItem() || !stopIfUsingItem.isEnabled())
                                    && isMoving());
                }
            } else if (!mc.options.getSprintToggled().getValue()) {
                // hold the sprint key while moving (with Sprint: Toggle, setPressed flips the toggle every tick instead,
                // so in that mode your own toggle is left in charge)
                mc.options.sprintKey.setPressed(isMoving());
            }
        }
    }

    /** Let go of the sprint key, otherwise you kept sprinting after turning AutoSprint off. */
    @Override
    public void onDisable() {
        if (mc.options != null && mc.getWindow() != null && !mc.options.getSprintToggled().getValue()) {
            mc.options.sprintKey.setPressed(KeyPresser.isPhysicallyHeld(mc.options.sprintKey));
        }
        super.onDisable();
    }
}