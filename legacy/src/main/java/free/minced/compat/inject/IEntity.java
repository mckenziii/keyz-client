package free.minced.compat.inject;

import free.minced.compat.EntityPose;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Modern Minecraft's Entity methods on old Minecraft's Entity (added to the class at build time by Loom's interface
 * injection, and at run time by free.minced.mixin.inject.EntityInject), so KeYZ's code calls them unchanged.
 */
public interface IEntity {
    default Entity keyz$entity() {
        return (Entity) (Object) this;
    }

    default double getX() { return keyz$entity().x; }
    default double getY() { return keyz$entity().y; }
    default double getZ() { return keyz$entity().z; }
    default int getBlockX() { return MathHelper.floor(keyz$entity().x); }
    default int getBlockY() { return MathHelper.floor(keyz$entity().y); }
    default int getBlockZ() { return MathHelper.floor(keyz$entity().z); }
    default Vec3d getPos() { return new Vec3d(keyz$entity().x, keyz$entity().y, keyz$entity().z); }
    default double getEyeY() { return keyz$entity().y + keyz$entity().getEyeHeight(); }
    default Vec3d getEyePos() { return new Vec3d(keyz$entity().x, this.getEyeY(), keyz$entity().z); }
    default float getStandingEyeHeight() { return keyz$entity().getEyeHeight(); }

    /** The position {@code tickDelta} of the way from last tick's to this tick's. */
    default Vec3d getLerpedPos(float tickDelta) {
        Entity e = keyz$entity();
        return new Vec3d(e.prevTickX + (e.x - e.prevTickX) * tickDelta, e.prevTickY + (e.y - e.prevTickY) * tickDelta, e.prevTickZ + (e.z - e.prevTickZ) * tickDelta);
    }

    default void setPosition(Vec3d pos) { keyz$entity().updatePosition(pos.x, pos.y, pos.z); }

    default float getYaw() { return keyz$entity().yaw; }
    default float getPitch() { return keyz$entity().pitch; }
    default void setYaw(float yaw) { keyz$entity().yaw = yaw; }
    default void setPitch(float pitch) { keyz$entity().pitch = pitch; }
    default float getYaw(float tickDelta) { return tickDelta == 1.0F ? keyz$entity().yaw : keyz$entity().prevYaw + (keyz$entity().yaw - keyz$entity().prevYaw) * tickDelta; }
    default float getPitch(float tickDelta) { return tickDelta == 1.0F ? keyz$entity().pitch : keyz$entity().prevPitch + (keyz$entity().pitch - keyz$entity().prevPitch) * tickDelta; }
    default Vec3d getRotationVec(float tickDelta) { return keyz$entity().getRotationVector(tickDelta); }

    default Vec3d getVelocity() { return new Vec3d(keyz$entity().velocityX, keyz$entity().velocityY, keyz$entity().velocityZ); }

    default void setVelocity(Vec3d velocity) { this.setVelocity(velocity.x, velocity.y, velocity.z); }

    default void setVelocity(double x, double y, double z) {
        Entity e = keyz$entity();
        e.velocityX = x;
        e.velocityY = y;
        e.velocityZ = z;
    }

    default void addVelocity(Vec3d velocity) { keyz$entity().addVelocity(velocity.x, velocity.y, velocity.z); }

    default boolean isOnGround() { return keyz$entity().onGround; }
    default void setOnGround(boolean onGround) { keyz$entity().onGround = onGround; }

    default int getId() { return keyz$entity().getEntityId(); }
    default float getWidth() { return keyz$entity().width; }
    default float getHeight() { return keyz$entity().height; }
    default boolean isRemoved() { return keyz$entity().removed; }
    default int getAge() { return keyz$entity().ticksAlive; }

    default boolean isSubmergedInWater() { return keyz$entity().isSubmergedIn(Material.WATER); }
    default boolean isInLava() { return keyz$entity().isTouchingLava(); }

    default boolean hasVehicle() {
        //? if >=1.12 {
        return keyz$entity().hasMount();
        //?} else
        /*return keyz$entity().vehicle != null;*/
    }

    default EntityPose getPose() {
        Entity e = keyz$entity();
        if (e instanceof PlayerEntity && ((PlayerEntity) e).isSleeping()) return EntityPose.SLEEPING;
        //? if >=1.12 {
        if (e instanceof LivingEntity && ((LivingEntity) e).method_13055()) return EntityPose.FALL_FLYING;
        //?}
        return e.isSneaking() ? EntityPose.CROUCHING : EntityPose.STANDING;
    }

    default boolean isInPose(EntityPose pose) { return this.getPose() == pose; }

}
