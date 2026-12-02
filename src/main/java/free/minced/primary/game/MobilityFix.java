package free.minced.primary.game;


import free.minced.Minced;
import free.minced.events.impl.input.EventKeyboardInput;
import free.minced.events.impl.mobility.EventFixVelocity;
import free.minced.events.impl.mobility.EventPlayerTravel;
import free.minced.events.impl.player.EventPlayerJump;
import free.minced.modules.impl.combat.AttackAura;
import free.minced.framework.render.InputCompat;
import free.minced.primary.IHolder;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class MobilityFix implements IHolder {

    public static float rotationYaw;
    public static float rotationPitch;
    
    public static float prevYaw;
    public static float prevPitch;


    public static void onJump(EventPlayerJump e) {
        if (Float.isNaN(rotationYaw) || Minced.getInstance().getModuleHandler().get(AttackAura.class).mobilityFix.is("Off"))
            return;

        if (e.isPre()) {
            prevYaw = mc.player.getYRot();
            prevPitch = mc.player.getXRot();

            mc.player.setYRot(rotationYaw);
            if (mc.player.isFallFlying()) {
                mc.player.setXRot(rotationPitch);
            }
        } else {
            mc.player.setYRot(prevYaw);
            mc.player.setXRot(prevPitch);
        }
    }

    public static void onPlayerMove(EventFixVelocity event) {
        if (Minced.getInstance().getModuleHandler().get(AttackAura.class).mobilityFix.is("Free")) {
            if (Float.isNaN(rotationYaw))
                return;
            event.setVelocity(fix(rotationYaw, event.getMovementInput(), event.getSpeed()));
        }
    }

    public static void modifyVelocity(EventPlayerTravel e) {

        if (Minced.getInstance().getModuleHandler().get(AttackAura.class).mobilityFix.is("Focused") && !Float.isNaN(rotationYaw)) {
            if (e.isPre()) {
                prevYaw = mc.player.getYRot();
                prevPitch = mc.player.getXRot();

                mc.player.setYRot(rotationYaw);
                if (mc.player.isFallFlying()) {
                    mc.player.setXRot(rotationPitch);
                }
            } else {
                mc.player.setYRot(prevYaw);
                mc.player.setXRot(prevPitch);
            }
        }
    }

    public static void onKeyInput(EventKeyboardInput e) {
        if (Minced.getInstance().getModuleHandler().get(AttackAura.class).mobilityFix.is("Free")) {
            if (Float.isNaN(rotationYaw))
                return;

            float mF = InputCompat.getMovementForward();
            float mS = InputCompat.getMovementSideways();
            float delta = (mc.player.getYRot() - rotationYaw) * Mth.DEG_TO_RAD;
            float cos = Mth.cos(delta);
            float sin = Mth.sin(delta);
            InputCompat.setMovementSideways(Math.round(mS * cos - mF * sin));
            InputCompat.setMovementForward(Math.round(mF * cos + mS * sin));
        }
    }

    private static Vec3 fix(float yaw, Vec3 movementInput, float speed) {
        double d = movementInput.lengthSqr();
        if (d < 1.0E-7)
            return Vec3.ZERO;
        Vec3 vec3d = (d > 1.0 ? movementInput.normalize() : movementInput).scale(speed);
        float f = Mth.sin(yaw * Mth.DEG_TO_RAD);
        float g = Mth.cos(yaw * Mth.DEG_TO_RAD);
        return new Vec3(vec3d.x * (double) g - vec3d.z * (double) f, vec3d.y, vec3d.z * (double) g + vec3d.x * (double) f);
    }


}
