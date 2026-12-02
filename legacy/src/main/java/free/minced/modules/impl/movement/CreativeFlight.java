package free.minced.modules.impl.movement;


import free.minced.events.Event;
import free.minced.events.impl.mobility.EventMove;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.game.MobilityHandler;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.entity.player.PlayerAbilities;

/**
 * Creative-style flying: double-tap jump to fly (also in survival, with "Survival Flying"),
 * then fly at a set speed and hover in place when you let go of the keys.
 * Speeds are in blocks per second (vanilla creative flying is about 11, 22 sprinting).
 */
@ModuleDescriptor(name = "CreativeFlight", category = ModuleCategory.MOVEMENT)
public class CreativeFlight extends Module {

    public final BooleanSetting survivalFlying = new BooleanSetting("Survival Flying", this, true);
    public final NumberSetting speed = new NumberSetting("Fly Speed", this, 20, 5, 100, 1);
    public final NumberSetting verticalSpeed = new NumberSetting("Up/Down Speed", this, 12, 2, 60, 1);

    /** True while this module (not the game mode) is what lets you fly. */
    private boolean grantedFlight;

    @Override
    public void onEvent(Event event) {
        if (mc.player == null) return;
        PlayerAbilities abilities = mc.player.getAbilities();

        if (event instanceof UpdatePlayerEvent) {
            // re-applied every tick: the server resends abilities on respawn, world change and game mode change
            if (survivalFlying.isEnabled() && !abilities.allowFlying) {
                abilities.allowFlying = true;
                grantedFlight = true;
            }
        }

        if (event instanceof EventMove move && abilities.flying && !mc.player.hasVehicle()) {
            double perTick = speed.getValue().doubleValue() / 20.0;
            double x = 0, z = 0;
            if (MobilityHandler.isMoving()) {
                double[] dir = MobilityHandler.forward(perTick);
                x = dir[0];
                z = dir[1];
            }
            double y = 0;
            double vertical = verticalSpeed.getValue().doubleValue() / 20.0;
            if (mc.options.jumpKey.isPressed()) y += vertical;
            if (mc.options.sneakKey.isPressed()) y -= vertical;

            move.setX(x);
            move.setY(y);
            move.setZ(z);
            move.setCancel(true);
            // keep the real velocity in step, so there's no drift from vanilla momentum when you stop flying
            mc.player.setVelocity(x, y, z);
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (mc.player == null || mc.interactionManager == null) return;
        if (grantedFlight) {
            PlayerAbilities abilities = mc.player.getAbilities();
            // creative and spectator players may fly anyway (the server sets these abilities for the game mode)
            boolean canFly = abilities.creativeMode || mc.interactionManager.isFlyingLocked();
            abilities.allowFlying = canFly;
            if (!canFly && abilities.flying) {
                abilities.flying = false;
                mc.player.sendAbilitiesUpdate();
            }
            grantedFlight = false;
        }
    }
}
