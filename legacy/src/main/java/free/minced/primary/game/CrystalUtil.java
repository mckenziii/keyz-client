package free.minced.primary.game;

import free.minced.compat.MathUtil;
import free.minced.compat.Effects;

import free.minced.compat.Compat;

import free.minced.Minced;
import free.minced.crystal.util.CrystalCompat;
import free.minced.modules.impl.combat.AntiBot;
import free.minced.primary.IHolder;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.EndCrystalEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import java.util.Set;
import java.util.function.Predicate;
//? if >=1.12 {
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
//?}

/**
 * Shared code for the crystal PvP modules: explosion damage prediction (the game's formula with armor,
 * Protection/Blast Protection, Resistance and difficulty), target picking, crystal spots, and clicking
 * either through key presses (vanilla click code) or directly (packets).
 */
public final class CrystalUtil implements IHolder {
    public static final float CRYSTAL_POWER = 6f;

    private CrystalUtil() {
    }

    // ---------------------------------------------------------------- damage

    /**
     * Damage {@code entity} would take from an explosion of {@code power} at {@code pos}.
     * {@code ignore} is a block that won't be there when it goes off; may be null.
     */
    public static float explosionDamage(LivingEntity entity, Vec3d pos, float power, BlockPos ignore) {
        if (entity instanceof PlayerEntity && (CrystalCompat.isCreative((PlayerEntity) entity) || ((PlayerEntity) entity).isSpectator())) return 0;
        double size = power * 2.0;
        double distance = Math.sqrt(entity.squaredDistanceTo(pos.x, pos.y, pos.z)) / size;
        if (distance > 1.0) return 0;
        double impact = (1.0 - distance) * exposure(pos, entity, ignore);
        float damage = (float) ((impact * impact + impact) / 2.0 * 7.0 * size + 1.0);

        if (entity instanceof PlayerEntity) {
            Difficulty difficulty = mc.world.getDifficulty();
            if (difficulty == Difficulty.PEACEFUL) return 0;
            if (difficulty == Difficulty.EASY) damage = Math.min(damage / 2f + 1f, damage);
            if (difficulty == Difficulty.HARD) damage = damage * 3f / 2f;
        }

        DamageSource source = CrystalCompat.explosionSource();
        damage = CrystalCompat.applyArmor(entity, damage, source);

        StatusEffectInstance resistance = entity.getStatusEffect(Effects.RESISTANCE);
        if (resistance != null) damage = Math.max(damage * (25 - (resistance.getAmplifier() + 1) * 5) / 25f, 0f);

        damage = CrystalCompat.applyProtection(entity, damage, source);
        return Math.max(damage, 0f);
    }

    /** Health left including absorption hearts. */
    public static float health(LivingEntity entity) {
        return entity.getHealth() + entity.getAbsorptionAmount();
    }

    /** The game's explosion exposure (share of the hitbox the blast can see), optionally ignoring one block. */
    public static float exposure(Vec3d source, Entity entity, BlockPos ignore) {
        Box box = entity.getBoundingBox();
        double stepX = 1.0 / ((box.maxX - box.minX) * 2.0 + 1.0);
        double stepY = 1.0 / ((box.maxY - box.minY) * 2.0 + 1.0);
        double stepZ = 1.0 / ((box.maxZ - box.minZ) * 2.0 + 1.0);
        double offX = (1.0 - Math.floor(1.0 / stepX) * stepX) / 2.0;
        double offZ = (1.0 - Math.floor(1.0 / stepZ) * stepZ) / 2.0;
        if (stepX < 0 || stepY < 0 || stepZ < 0) return 0;
        int seen = 0, total = 0;
        for (double x = 0; x <= 1; x += stepX) {
            for (double y = 0; y <= 1; y += stepY) {
                for (double z = 0; z <= 1; z += stepZ) {
                    Vec3d point = new Vec3d(MathUtil.lerp(x, box.minX, box.maxX) + offX, MathUtil.lerp(y, box.minY, box.maxY),
                            MathUtil.lerp(z, box.minZ, box.maxZ) + offZ);
                    if (!blocked(point, source, ignore)) seen++;
                    total++;
                }
            }
        }
        return total == 0 ? 0 : (float) seen / total;
    }

    private static boolean blocked(Vec3d from, Vec3d to, BlockPos ignore) {
        return CrystalCompat.traverse(from, to, pos -> {
            if (pos.equals(ignore)) return null;
            return CrystalCompat.vanillaRayHit(mc.world.getBlockState(pos), pos, from, to) ? Boolean.TRUE : null;
        }) != null;
    }

    // ---------------------------------------------------------------- targets

    /** Nearest valid enemy within {@code range}: not you, not a friend, not a bot, not in creative/spectator. */
    public static LivingEntity findTarget(double range, boolean players, boolean mobs) {
        LivingEntity best = null;
        double bestDistance = range * range;
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity) || entity == mc.player || !entity.isAlive() || entity instanceof ArmorStandEntity) continue;
            LivingEntity living = (LivingEntity) entity;
            if (living instanceof PlayerEntity) {
                PlayerEntity player = (PlayerEntity) living;
                if (!players || CrystalCompat.isCreative(player) || player.isSpectator()) continue;
                if (Minced.getInstance().getPartnerHandler().isFriend(player)) continue;
                if (Minced.getInstance().getModuleHandler().get(AntiBot.class).isEnabled() && AntiBot.isBot(player)) continue;
            } else if (!(mobs && living instanceof MobEntity)) continue;
            double distance = mc.player.squaredDistanceTo(living);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = living;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- spots

    /**
     * Can a crystal go on top of {@code base} (obsidian/bedrock, room above, nothing in the way)? Up to 1.12 the
     * crystal needs two free (air or replaceable) blocks above the base.
     */
    public static boolean canPlaceCrystal(BlockPos base, Set<Integer> ignoredCrystals) {
        BlockState state = mc.world.getBlockState(base);
        if (state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) return false;
        BlockPos up = base.up();
        if (!CrystalCompat.crystalSpaceFree(up)) return false;
        Box space = new Box(up.getX(), up.getY(), up.getZ(), up.getX() + 1, up.getY() + 2, up.getZ() + 1);
        for (Entity entity : mc.world.getEntitiesIn(null, space)) {
            if (entity instanceof EndCrystalEntity && ignoredCrystals.contains(entity.getEntityId())) continue;
            if (!entity.isAlive()) continue;
            return false;
        }
        return true;
    }

    /** Where the crystal's explosion happens when placed on {@code base}. */
    public static Vec3d crystalPos(BlockPos base) {
        return new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
    }

    /** Right-click on the top face of {@code base}. */
    public static BlockHitResult topFace(BlockPos base) {
        return new BlockHitResult(new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5), Direction.UP, base);
    }

    /**
     * A click that places a block into {@code pos}: on the face of a solid, non-interactive neighbour.
     * Null if there's no such neighbour or something is in the way.
     */
    public static BlockHitResult placeClick(BlockPos pos, BlockState toPlace) {
        if (!CrystalCompat.isReplaceable(mc.world.getBlockState(pos))) return null;
        Box shape = CrystalCompat.collisionBox(toPlace, pos);
        if (shape != null && CrystalCompat.entityBlocks(shape)) return null;
        BlockHitResult best = null;
        double bestDistance = Double.MAX_VALUE;
        Vec3d eye = mc.player.getEyePos();
        for (Direction dir : Direction.values()) {
            BlockPos neighbour = pos.offset(dir);
            BlockState state = mc.world.getBlockState(neighbour);
            if (CrystalCompat.isReplaceable(state) || !CrystalCompat.isSolid(state)) continue;
            if (state.getBlock() instanceof BlockWithEntity) continue; // clicking would open/use it
            Direction side = dir.getOpposite();
            Vec3d hit = MathUtil.ofCenter(neighbour).add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5);
            double distance = eye.squaredDistanceTo(hit);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = new BlockHitResult(hit, side, neighbour);
            }
        }
        return best;
    }

    /** Is the point in reach: within {@code range}, or within {@code wallRange} if a block is in the way. */
    public static boolean inReach(Vec3d point, BlockPos expected, double range, double wallRange) {
        Vec3d eye = mc.player.getEyePos();
        double distance = eye.squaredDistanceTo(point);
        if (distance > range * range) return false;
        if (distance <= wallRange * wallRange) return true;
        BlockHitResult hit = CrystalCompat.raycast(eye, point, true, false);
        return hit == null || hit.getType() == BlockHitResult.Type.MISS || (expected != null && expected.equals(hit.getBlockPos()));
    }

    // ---------------------------------------------------------------- inventory and clicking

    /** First hotbar slot (0-8) whose item matches, or -1. */
    public static int hotbarSlot(Predicate<ItemStack> matches) {
        for (int i = 0; i < 9; i++) {
            if (matches.test(mc.player.getInventory().getStack(i))) return i;
        }
        return -1;
    }

    public static void select(int slot, boolean keys) {
        if (slot < 0 || slot > 8) return;
        if (keys) KeyPresser.selectHotbar(slot);
        else Compat.setSelectedSlot(mc.player.getInventory(), slot);
    }

    /** Right-clicks a block face with the main hand: through the use key (aimed at it) or directly. */
    public static void use(BlockHitResult hit, boolean keys) {
        if (keys) {
            KeyPresser.pressUseOn(hit);
            return;
        }
        if (CrystalCompat.interactBlock(hit)) CrystalCompat.swing();
    }

    //? if >=1.12 {
    /** Right-clicks a block face with either hand: through the use key (aimed at it) or directly. */
    public static void use(BlockHitResult hit, Hand hand, boolean keys) {
        if (keys) {
            KeyPresser.pressUseOn(hit);
            return;
        }
        ActionResult result = mc.interactionManager.interactBlock(mc.player, hand, hit);
        if (result == ActionResult.SUCCESS) mc.player.swingHand(hand);
    }
    //?}

    /** Hits an entity: through the attack key (aimed at it) or directly. */
    public static void attack(Entity entity, boolean keys) {
        if (keys) {
            KeyPresser.pressAttackOn(new BlockHitResult(entity));
            return;
        }
        mc.interactionManager.attackEntity(mc.player, entity);
        CrystalCompat.swing();
    }
}
