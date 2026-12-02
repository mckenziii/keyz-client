package free.minced.modules.impl.movement;

import free.minced.compat.FallDistance;

import free.minced.compat.Effects;

import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.mobility.EventMove;
import free.minced.events.impl.player.EventSprint;
import free.minced.events.impl.player.EventSync;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.mixin.accesors.IClientPlayerEntity;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.combat.CombatCompat;
import free.minced.primary.game.InventoryHandler;
import free.minced.primary.game.MobilityHandler;
import free.minced.systems.SharedClass;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import free.minced.compat.SlotActionType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
//? if >=1.12 {
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
//?}

@ModuleDescriptor(name = "Strafe", category = ModuleCategory.MOVEMENT)
public class Strafe extends Module {
    // the Elytra mode needs an elytra (1.9+)
    //? if >=1.12 {
    public final ModeSetting mode = new ModeSetting("Mode", this, "None", "None", "Elytra");
    //?} else
    /*public final ModeSetting mode = new ModeSetting("Mode", this, "None", "None");*/
    private final NumberSetting setSpeed = new NumberSetting("Speed", this, 1.3F, 0.0F, 2f, 0.1f, () -> !mode.is("Elytra"));
    public final BooleanSetting force = new BooleanSetting("Force", this, false, () -> !mode.is("Elytra"));

    public static double oldSpeed, contextFriction, fovval;
    public static boolean needSwap, needSprintState, disabled;
    public static int noSlowTicks;
    static long disableTime;

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventMove e) {
            onMove(e);
        } else if (event instanceof EventSync e) {
            onSync(e);
        } else if (event instanceof PacketEvent.Receive e) {
            onPacketReceive(e);
        } else if (event instanceof EventSprint e) {
            actionEvent(e);
        } else if (event instanceof UpdatePlayerEvent e) {
            onUpdate(e);
        }
    }

    private boolean fovSaved;

    // super.onEnable() first: when Strafe was saved as on, this runs at startup before the game options exist,
    // and the early return used to skip registering, so Strafe showed ON but did nothing.
    @Override
    public void onEnable() {
        super.onEnable();
        oldSpeed = 0.0;
        if (mc.options != null) {
            fovval = mc.options.getFovEffectScale().getValue();
            fovSaved = true;
            mc.options.getFovEffectScale().setValue(0d);
        }
    }

    // only restore an FOV-effects value we actually saved (otherwise it reset the slider to 0%)
    @Override
    public void onDisable() {
        super.onDisable();
        if (mc.options != null && fovSaved) {
            mc.options.getFovEffectScale().setValue(fovval);
            fovSaved = false;
        }
    }

    public void onMove(EventMove event) {
        int elytraSlot = InventoryHandler.getElytra();
        if (mode.is("Elytra") && elytraSlot != -1) {
            if (isMoving() && !mc.player.isOnGround()
                    && CombatCompat.collides(mc.player, mc.player.getBoundingBox().offset(0.0, event.getY(), 0.0f)) && disabled) {
                oldSpeed = setSpeed.getValue().doubleValue();
            }
        }

        if (canStrafe()) {
            if (isMoving()) {
                double[] motions = MobilityHandler.forward(calculateSpeed(event));

                event.setX(motions[0]);
                event.setZ(motions[1]);
            } else {
                oldSpeed = 0;
                event.setX(0);
                event.setZ(0);
            }
            event.setCancel(true);
        } else {
            oldSpeed = 0;
        }
    }

    private static double getPrevX(net.minecraft.entity.Entity e) {
        return e.prevX;
    }
    private static double getPrevZ(net.minecraft.entity.Entity e) {
        return e.prevZ;
    }

    public void onSync(EventSync e) {
        oldSpeed = Math.hypot(mc.player.getX() - getPrevX(mc.player), mc.player.getZ() - getPrevZ(mc.player)) * contextFriction;
    }

    public void onPacketReceive(PacketEvent.Receive e) {
        if (e.getPacket() instanceof PlayerPositionLookS2CPacket) {
            oldSpeed = 0;
        }
    }

    public void actionEvent(EventSprint eventAction) {
        if (canStrafe()) {
            if (SharedClass.serverSprint != needSprintState) {
                eventAction.setSprintState(!SharedClass.serverSprint);
            }
        }
        if (needSwap) {
            eventAction.setSprintState(!lastSprinting());
            needSwap = false;
        }
    }

    public void onUpdate(UpdatePlayerEvent event) {
        if ((mode.is("Elytra") && InventoryHandler.getElytra() != -1 && !mc.player.isOnGround() && FallDistance.of(mc.player) > 0 && !disabled)
                && (!CombatCompat.collides(mc.player, mc.player.getBoundingBox().offset(0.0, -1.1f, 0.0f)) || force.isEnabled())) {
            disabler(InventoryHandler.getElytra());
        }
        if (mc.player.isOnGround()) {
            disabled = false;
        }
    }
    public double calculateSpeed(EventMove move) {
        float speedAttributes = getAIMoveSpeed();
        final float frictionFactor = CombatCompat.slipperiness(new BlockPos(mc.player.getX(), getBoundingBox().minY - move.getY(), mc.player.getZ())) * 0.91F;
        float n6 = CombatCompat.hasEffect(mc.player, Effects.JUMP_BOOST) && mc.player.isUsingItem() ? 0.88f : (float) (oldSpeed > 0.32 && mc.player.isUsingItem() ? 0.88 : 0.91F);
        if (mc.player.isOnGround())
            n6 = frictionFactor;

        float n7 = (float) (0.1631f / Math.pow(n6, 3.0f));
        float n8;
        if (mc.player.isOnGround()) {
            n8 = speedAttributes * n7;
            if (move.getY() > 0)
                n8 += mode.is("Elytra") && InventoryHandler.getElytra() != -1 && (disabled && System.currentTimeMillis() - disableTime < 300) ? 0.65f : 0.2f;
            disabled = false;
        } else n8 = 0.0255f;

        boolean noslow = false;
        double max2 = oldSpeed + n8;
        double max = 0.0;

        if (mc.player.isUsingItem() && move.getY() <= 0 ) {
            double n10 = oldSpeed + n8 * 0.25;
            double motionY2 = move.getY();
            if (motionY2 != 0.0 && Math.abs(motionY2) < 0.08) {
                n10 += 0.055;
            }
            if (max2 > (max = Math.max(0.043, n10))) {
                noslow = true;
                ++noSlowTicks;
            } else {
                noSlowTicks = Math.max(noSlowTicks - 1, 0);
            }
        } else {
            noSlowTicks = 0;
        }

        if (noSlowTicks > 3) max2 = max - 0.019;
        else max2 = Math.max(noslow ? 0 : 0.25, max2) - (mc.player.ticksAlive % 2 == 0 ? 0.001 : 0.002);

        contextFriction = n6;
        if (!mc.player.isOnGround()) {
            needSprintState = !lastSprinting();
            needSwap = true;
        } else needSprintState = false;
        return max2;
    }

    public float getAIMoveSpeed() {
        boolean prevSprinting = mc.player.isSprinting();
        mc.player.setSprinting(false);
        float speed = mc.player.getMovementSpeed() * 1.3f;
        mc.player.setSprinting(prevSprinting);
        return speed;
    }

    /** Whether the server last heard that you're sprinting. */
    private static boolean lastSprinting() {
        return ((IClientPlayerEntity) mc.player).getLastSprinting();
    }

    /** Swaps the elytra on, asks to start gliding (twice) and swaps it back (elytra are 1.9+). */
    public static void disabler(int elytra) {
        //? if >=1.12 {
        if (System.currentTimeMillis() - disableTime > 190L) {
            if (elytra != -2) {
                mc.interactionManager.clickSlot(0, elytra, 1, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(0, 6, 1, SlotActionType.PICKUP, mc.player);
            }

            free.minced.primary.IHolder.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_FALL_FLYING));
            free.minced.primary.IHolder.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_FALL_FLYING));

            if (elytra != -2) {
                mc.interactionManager.clickSlot(0, 6, 1, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(0, elytra, 1, SlotActionType.PICKUP, mc.player);
            }
            disableTime = System.currentTimeMillis();
        }
        //?}
        disabled = true;
    }

    public boolean canStrafe() {
        if (mc.player.isSneaking()) {
            return false;
        }
        if (mc.player.isInLava()) {
            return false;
        }
        if (Minced.getInstance().getModuleHandler().get(Speed.class).isEnabled()) {
            return false;
        }
        if (mc.player.isSubmergedInWater()) {
            return false;
        }
        return !mc.player.getAbilities().flying;
    }

    public Box getBoundingBox() {
        return new Box(mc.player.getX() - 0.1, mc.player.getY(), mc.player.getZ() - 0.1, mc.player.getX() + 0.1, mc.player.getY() + 1, mc.player.getZ() + 0.1);
    }
}