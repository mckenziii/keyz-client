package free.minced.primary.game;

import free.minced.compat.Effects;

import free.minced.compat.Compat;


import free.minced.framework.render.InputCompat;
import free.minced.primary.IHolder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

public class MobilityHandler implements IHolder {

    private static float getMovementForward() {
        return InputCompat.getMovementForward();
    }

    private static float getMovementSideways() {
        return InputCompat.getMovementSideways();
    }

    public static boolean isMoving() {
        return getMovementForward() != 0.0 || getMovementSideways() != 0.0;
    }

    public static double getSpeed() {
        return Math.hypot(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().z);
    }

    public static Vec3 getRotationVector(float pitch, float yaw) {
        float f = pitch * 0.017453292F;
        float g = -yaw * 0.017453292F;
        float h = Mth.cos(g);
        float i = Mth.sin(g);
        float j = Mth.cos(f);
        float k = Mth.sin(f);
        return new Vec3(i * j, -k, h * j);
    }

    public static double[] forward(final double d) {
        float f = getMovementForward();
        float f2 = getMovementSideways();
        float f3 = mc.player.getYRot();
        if (f != 0.0f) {
            if (f2 > 0.0f) {
                f3 += ((f > 0.0f) ? -45 : 45);
            } else if (f2 < 0.0f) {
                f3 += ((f > 0.0f) ? 45 : -45);
            }
            f2 = 0.0f;
            if (f > 0.0f) {
                f = 1.0f;
            } else if (f < 0.0f) {
                f = -1.0f;
            }
        } else {
            // sideways only: use the direction, not the raw input (other modules can scale the input, e.g. NoSlowDown)
            f2 = Math.signum(f2);
        }
        final double d2 = Math.sin(Math.toRadians(f3 + 90.0f));
        final double d3 = Math.cos(Math.toRadians(f3 + 90.0f));
        final double d4 = f * d * d3 + f2 * d * d2;
        final double d5 = f * d * d2 - f2 * d * d3;
        return new double[]{d4, d5};
    }

    public static void setMotion(double speed) {
        double forward = getMovementForward();
        double strafe = getMovementSideways();
        float yaw = mc.player.getYRot();
        if (forward == 0 && strafe == 0) {
            mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, 0);
        } else {
            if (forward != 0) {
                if (strafe > 0) {
                    yaw += (float) (forward > 0 ? -45 : 45);
                } else if (strafe < 0) {
                    yaw += (float) (forward > 0 ? 45 : -45);
                }
                strafe = 0;
                if (forward > 0) {
                    forward = 1;
                } else if (forward < 0) {
                    forward = -1;
                }
            }
            double sin = Mth.sin((float) Math.toRadians(yaw + 90));
            double cos = Mth.cos((float) Math.toRadians(yaw + 90));
            mc.player.setDeltaMovement(forward * speed * cos + strafe * speed * sin, mc.player.getDeltaMovement().y, forward * speed * sin - strafe * speed * cos);
        }
    }

    public static float getMoveDirection() {
        double forward = getMovementForward();
        double strafe = getMovementSideways();

        if (strafe > 0) {
            strafe = 1;
        } else if (strafe < 0) {
            strafe = -1;
        }

        float yaw = mc.player.getYRot();
        if (forward == 0 && strafe == 0) {
            return yaw;
        } else {
            if (forward != 0) {
                if (strafe > 0)
                    yaw += forward > 0 ? -45f : -135f;
                else if (strafe < 0)
                    yaw += forward > 0 ? 45f : 135f;
                else if (forward < 0) {
                    yaw += 180f;
                }
            }
            if (forward == 0) {
                if (strafe > 0)
                    yaw -= 90f;
                else if (strafe < 0)
                    yaw += 90f;
            }
        }

        return yaw;
    }

    public static double getJumpSpeed() {
        double jumpSpeed = 0.3999999463558197;
        if (mc.player.hasEffect(Effects.JUMP_BOOST)) {
            double amplifier = mc.player.getEffect(Effects.JUMP_BOOST).getAmplifier();
            jumpSpeed += (amplifier + 1) * 0.1;
        }
        return jumpSpeed;
    }

}