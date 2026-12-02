package free.minced.crystal.util;

import free.minced.compat.Compat;
import free.minced.crystal.CrystalPvP;
import java.util.function.Function;
import net.minecraft.block.BlockState;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.explosion.Explosion;
//? if >=1.12 {
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageUtils;
import net.minecraft.util.Hand;
//?} else {
/*import java.util.Map;
import net.minecraft.enchantment.Enchantment;
*///?}

/**
 * What the crystal PvP code needs from old Minecraft that modern Minecraft has built in: block state checks, the
 * block raycast with a per-block hook (modern BlockView.raycast), clicks, and the vanilla damage reductions.
 */
public final class CrystalCompat {
    private CrystalCompat() {
    }

    // ---- block states ----

    public static Material material(BlockState state) {
        //? if >=1.12 {
        return state.getMaterial();
        //?} else
        /*return state.getBlock().getMaterial();*/
    }

    public static boolean isAir(BlockState state) {
        return material(state) == Material.AIR;
    }

    public static boolean isReplaceable(BlockState state) {
        return material(state).isReplaceable();
    }

    /** Modern isSolidBlock: a full cube that blocks movement. */
    public static boolean isSolid(BlockState state) {
        //? if >=1.12 {
        return state.getMaterial().blocksMovement() && state.method_11730();
        //?} else
        /*return state.getBlock().isNormalBlock();*/
    }

    /** The block's collision box in world coordinates, or null if it has none (air, plants, ...). */
    public static Box collisionBox(BlockState state, BlockPos pos) {
        //? if >=1.12 {
        Box box = state.method_11726(CrystalPvP.mc.world, pos);
        return box == null ? null : box.offset(pos);
        //?} else
        /*return state.getBlock().getCollisionBox(CrystalPvP.mc.world, pos, state);*/
    }

    /** Explosion resistance as modern Minecraft reports it (obsidian 1200, stone 6). */
    public static float blastResistance(BlockState state) {
        return state.getBlock().getBlastResistance(null);
    }

    /** Does the segment from start to end pass through the block's collision box? */
    public static boolean collisionHit(BlockState state, BlockPos pos, Vec3d start, Vec3d end) {
        Box box = collisionBox(state, pos);
        return box != null && box.method_585(start, end) != null;
    }

    /**
     * The per-block test of the game's own World.rayTrace(start, end), which explosions use for exposure: any block
     * that can be targeted, by its outline (so on these versions grass and flowers shield too).
     */
    public static boolean vanillaRayHit(BlockState state, BlockPos pos, Vec3d start, Vec3d end) {
        if (!state.getBlock().canCollide(state, false)) return false;
        //? if >=1.12 {
        return state.method_11711(CrystalPvP.mc.world, pos, start, end) != null;
        //?} else
        /*return state.getBlock().rayTrace(CrystalPvP.mc.world, pos, start, end) != null;*/
    }

    /**
     * Room for an end crystal at {@code pos} (the block above the obsidian)? Up to 1.12 the crystal needs two free
     * blocks, air or replaceable ones like grass (1.13+ needs only {@code pos} to be air).
     */
    public static boolean crystalSpaceFree(BlockPos pos) {
        return isReplaceable(CrystalPvP.mc.world.getBlockState(pos)) && isReplaceable(CrystalPvP.mc.world.getBlockState(pos.up()));
    }

    /** Is something that blocks building (a mob, a player, an end crystal, a boat...) inside the box? */
    public static boolean entityBlocks(Box box) {
        for (Entity entity : CrystalPvP.mc.world.getEntitiesIn(null, box)) {
            if (!entity.removed && entity.inanimate) return true;
        }
        return false;
    }

    // ---- ray casts ----

    /**
     * Walks the blocks the segment from start to end passes through, in order (modern BlockView.raycast), and returns
     * the first non-null result of {@code hit}, or null.
     */
    public static <T> T traverse(Vec3d start, Vec3d end, Function<BlockPos, T> hit) {
        if (start.x == end.x && start.y == end.y && start.z == end.z) return null;
        double ex = lerp(-1.0E-7, end.x, start.x);
        double ey = lerp(-1.0E-7, end.y, start.y);
        double ez = lerp(-1.0E-7, end.z, start.z);
        double sx = lerp(-1.0E-7, start.x, end.x);
        double sy = lerp(-1.0E-7, start.y, end.y);
        double sz = lerp(-1.0E-7, start.z, end.z);
        int x = MathHelper.floor(sx);
        int y = MathHelper.floor(sy);
        int z = MathHelper.floor(sz);
        T result = hit.apply(new BlockPos(x, y, z));
        if (result != null) return result;
        double dx = ex - sx;
        double dy = ey - sy;
        double dz = ez - sz;
        int stepX = sign(dx);
        int stepY = sign(dy);
        int stepZ = sign(dz);
        double deltaX = stepX == 0 ? Double.MAX_VALUE : stepX / dx;
        double deltaY = stepY == 0 ? Double.MAX_VALUE : stepY / dy;
        double deltaZ = stepZ == 0 ? Double.MAX_VALUE : stepZ / dz;
        double tX = deltaX * (stepX > 0 ? 1.0 - fract(sx) : fract(sx));
        double tY = deltaY * (stepY > 0 ? 1.0 - fract(sy) : fract(sy));
        double tZ = deltaZ * (stepZ > 0 ? 1.0 - fract(sz) : fract(sz));
        while (tX <= 1.0 || tY <= 1.0 || tZ <= 1.0) {
            if (tX < tY) {
                if (tX < tZ) {
                    x += stepX;
                    tX += deltaX;
                } else {
                    z += stepZ;
                    tZ += deltaZ;
                }
            } else if (tY < tZ) {
                y += stepY;
                tY += deltaY;
            } else {
                z += stepZ;
                tZ += deltaZ;
            }
            result = hit.apply(new BlockPos(x, y, z));
            if (result != null) return result;
        }
        return null;
    }

    /**
     * Modern world.raycast(new RaycastContext(start, end, shape, fluids, entity)): {@code collider} skips blocks
     * without a collision box (COLLIDER), otherwise outlines count (OUTLINE). Null when nothing is hit.
     */
    public static BlockHitResult raycast(Vec3d start, Vec3d end, boolean collider, boolean fluids) {
        return CrystalPvP.mc.world.rayTrace(start, end, fluids, collider, false);
    }

    private static double lerp(double delta, double start, double end) {
        return start + delta * (end - start);
    }

    private static int sign(double value) {
        return value == 0.0 ? 0 : (value > 0.0 ? 1 : -1);
    }

    private static double fract(double value) {
        return value - Math.floor(value);
    }

    // ---- clicks ----

    /** Swings the main hand (arm animation + packet). */
    public static void swing() {
        //? if >=1.12 {
        CrystalPvP.mc.player.swingHand(Hand.MAIN_HAND);
        //?} else
        /*CrystalPvP.mc.player.swingHand();*/
    }

    /** Right-clicks a block face with the main hand, like the use key does. True if the click did something. */
    public static boolean interactBlock(BlockHitResult hit) {
        //? if >=1.12 {
        return CrystalPvP.mc.interactionManager.interactBlock(CrystalPvP.mc.player, Hand.MAIN_HAND, hit) == ActionResult.SUCCESS;
        //?} else
        /*return CrystalPvP.mc.interactionManager.interactBlock(CrystalPvP.mc.player, hit);*/
    }

    /** Uses the main hand item in the air (throw, drink, eat). True if it did something. */
    public static boolean interactItem() {
        //? if >=1.12 {
        return CrystalPvP.mc.interactionManager.interactItem(CrystalPvP.mc.player, Hand.MAIN_HAND) == ActionResult.SUCCESS;
        //?} else
        /*return CrystalPvP.mc.interactionManager.interactItem(CrystalPvP.mc.player);*/
    }

    // ---- players ----

    /** Is the player in creative mode? Other players' game mode comes from the tab list, like 1.9+ does it. */
    public static boolean isCreative(PlayerEntity player) {
        //? if >=1.12 {
        return player.isCreative();
        //?} else {
        /*if (player == CrystalPvP.mc.player) return player.abilities.creativeMode;
        net.minecraft.client.network.PlayerListEntry entry = CrystalPvP.mc.getNetworkHandler() == null
            ? null : CrystalPvP.mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
        return entry != null && entry.getGameMode() == net.minecraft.world.level.LevelInfo.GameMode.CREATIVE;
        *///?}
    }

    // ---- damage ----

    public static DamageSource explosionSource() {
        return DamageSource.explosion((Explosion) null);
    }

    /** Armor points (1.9+ also armor toughness) applied to the damage, like LivingEntity.applyArmorToDamage. */
    public static float applyArmor(LivingEntity entity, float damage, DamageSource source) {
        if (source.bypassesArmor()) return damage;
        //? if >=1.12 {
        return DamageUtils.getDamageAfterProtection(damage, entity.getArmorProtectionValue(),
                (float) entity.getAttributeValue(EntityAttributes.GENERIC_ARMOR_TOUGHNESS));
        //?} else
        /*return damage * (25 - entity.getArmorProtectionValue()) / 25.0F;*/
    }

    /** Protection enchantment points of the worn armor against the source (1.8 rolls them: this is the lowest roll). */
    public static int protectionPoints(LivingEntity entity, DamageSource source) {
        //? if >=1.12 {
        return EnchantmentHelper.getProtectionAmount(entity.getArmorItems(), source);
        //?} else {
        /*int points = 0;
        for (ItemStack stack : Compat.armor(entity)) {
            if (Compat.isEmpty(stack)) continue;
            for (Map.Entry<Integer, Integer> e : EnchantmentHelper.get(stack).entrySet()) {
                Enchantment enchantment = Enchantment.byRawId(e.getKey());
                if (enchantment != null) points += enchantment.getProtectionAmount(e.getValue(), source);
            }
        }
        points = Math.max(0, Math.min(points, 25));
        return points + 1 >> 1;
        *///?}
    }

    /** Protection points applied to the damage, like LivingEntity.applyEnchantmentsToDamage (without Resistance). */
    public static float applyProtection(float damage, int points) {
        //? if >=1.12 {
        return DamageUtils.method_12937(damage, points);
        //?} else {
        /*points = Math.min(points, 20);
        return points > 0 ? damage * (25 - points) / 25.0F : damage;
        *///?}
    }

    /** The worn armor's protection enchantments applied to the damage. */
    public static float applyProtection(LivingEntity entity, float damage, DamageSource source) {
        if (source.isUnblockable()) return damage;
        return applyProtection(damage, protectionPoints(entity, source));
    }

    /** The main hand stack: never null on 1.12 (the empty stack), may be null on 1.8. */
    public static ItemStack mainHand(LivingEntity entity) {
        return Compat.mainHand(entity);
    }
}
