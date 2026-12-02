package free.minced.modules.impl.combat;

import free.minced.compat.Compat;
import net.minecraft.block.BlockState;
import net.minecraft.block.material.Material;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
//? if >=1.12 {
import net.minecraft.util.Hand;
//?} else {
/*import net.minecraft.item.PotionItem;
*///?}

/**
 * What the combat and movement modules need that differs between 1.8.9, 1.12.2 and modern Minecraft (which they
 * were written for) and isn't in the shared {@link Compat}.
 */
public final class CombatCompat {
    private CombatCompat() {
    }

    /** Modern Vec3d.ZERO (1.8.9's Vec3d has no such constant). */
    public static final Vec3d ZERO = new Vec3d(0.0, 0.0, 0.0);

    /** Vec3d.equals(ZERO) (1.8.9's Vec3d has no equals). */
    public static boolean isZero(Vec3d v) {
        return v.x == 0.0 && v.y == 0.0 && v.z == 0.0;
    }

    /** hasStatusEffect that is false for effects this version doesn't have (they're null in Effects on 1.8.9). */
    public static boolean hasEffect(LivingEntity entity, StatusEffect effect) {
        return effect != null && entity.hasStatusEffect(effect);
    }

    /** Swings the main hand, like a hit (the client player also tells the server). */
    public static void swingMainHand(PlayerEntity player) {
        //? if >=1.12 {
        player.swingHand(Hand.MAIN_HAND);
        //?} else
        /*player.swingHand();*/
    }

    /** What modern getName().getString() gives: a player's profile name, otherwise the entity's name. */
    public static String name(Entity entity) {
        if (entity instanceof PlayerEntity) return ((PlayerEntity) entity).getGameProfile().getName();
        return entity.getName().asUnformattedString();
    }

    /** An item stack's display name (modern stack.getName().getString()), "" for no item. */
    public static String stackName(ItemStack stack) {
        return Compat.isEmpty(stack) ? "" : stack.getCustomName();
    }

    /** Is it a shield? (No shields before 1.9.) */
    public static boolean isShield(ItemStack stack) {
        //? if >=1.12 {
        return !Compat.isEmpty(stack) && stack.getItem() == Items.SHIELD;
        //?} else
        /*return false;*/
    }

    /** A splash potion (1.8 marks potions as splash by their damage value). */
    public static boolean isSplashPotion(ItemStack stack) {
        if (Compat.isEmpty(stack)) return false;
        //? if >=1.12 {
        return stack.getItem() == Items.SPLASH_POTION;
        //?} else
        /*return stack.getItem() == Items.POTION && PotionItem.isThrowable(stack.getData());*/
    }

    /** Durability left, 1 = new, 0 for no item. */
    public static float durability(ItemStack stack) {
        if (Compat.isEmpty(stack) || stack.getMaxDamage() <= 0) return 0.0F;
        return (stack.getMaxDamage() - stack.getDamage()) / (float) stack.getMaxDamage();
    }

    // ---- blocks ----

    /** The block's material (on the block state from 1.9, on the block before). */
    public static Material material(BlockState state) {
        //? if >=1.12 {
        return state.getMaterial();
        //?} else
        /*return state.getBlock().getMaterial();*/
    }

    /** Modern BlockState.isReplaceable(): air, grass, fluids, snow layers... */
    public static boolean isReplaceable(BlockState state) {
        return material(state).isReplaceable();
    }

    /** Modern BlockState.isSolid(). */
    public static boolean isSolid(BlockState state) {
        return material(state).isSolid();
    }

    /** How slippery the block at a position is (modern Block.getSlipperiness()). */
    public static float slipperiness(BlockPos pos) {
        return MinecraftClient.getInstance().world.getBlockState(pos).getBlock().slipperiness;
    }

    /** Would the entity collide with anything in this box? (modern world.getBlockCollisions(entity, box) not empty) */
    public static boolean collides(Entity entity, Box box) {
        return !MinecraftClient.getInstance().world.doesBoxCollide(entity, box).isEmpty();
    }

    // ---- maths and rays ----

    /** Modern Vec3d.fromPolar(pitch, yaw): the unit vector an entity with this rotation looks along. */
    public static Vec3d fromPolar(float pitch, float yaw) {
        float cosYaw = MathHelper.cos(-yaw * 0.017453292F - (float) Math.PI);
        float sinYaw = MathHelper.sin(-yaw * 0.017453292F - (float) Math.PI);
        float cosPitch = -MathHelper.cos(-pitch * 0.017453292F);
        float sinPitch = MathHelper.sin(-pitch * 0.017453292F);
        return new Vec3d(sinYaw * cosPitch, sinPitch, cosYaw * cosPitch);
    }

    /** v * scale (1.8.9's Vec3d has no multiply). */
    public static Vec3d scale(Vec3d v, double scale) {
        return new Vec3d(v.x * scale, v.y * scale, v.z * scale);
    }

    /** The box grown by {@code value} on every side (1.8.9's Box has no single-value expand). */
    public static Box expand(Box box, double value) {
        return box.expand(value, value, value);
    }

    /** The first block outline on the segment, or null if it reaches {@code to} (modern raycast + BLOCK check). */
    public static BlockHitResult raycastBlock(Vec3d from, Vec3d to) {
        BlockHitResult hit = Compat.raycastBlocks(from, to, false);
        return hit.type == BlockHitResult.Type.BLOCK ? hit : null;
    }

    /** Modern changeLookDirection: turns the view by mouse movement (0.15 degrees per unit), clamping the pitch. */
    public static void changeLookDirection(Entity entity, double dx, double dy) {
        entity.increaseTransforms((float) dx, (float) dy);
    }
}
