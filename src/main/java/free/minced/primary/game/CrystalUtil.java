package free.minced.primary.game;

import free.minced.compat.Effects;

import free.minced.compat.Compat;

import free.minced.Minced;
import free.minced.modules.impl.combat.AntiBot;
import free.minced.primary.IHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Shared code for the crystal PvP modules: explosion damage prediction (vanilla formula with armor,
 * Protection/Blast Protection, Resistance and difficulty), target picking, crystal spots, and clicking
 * either through key presses (vanilla click code) or directly (packets).
 */
public final class CrystalUtil implements IHolder {
    public static final float CRYSTAL_POWER = 6f;
    public static final float ANCHOR_POWER = 5f;

    private CrystalUtil() {
    }

    // ---------------------------------------------------------------- damage

    /**
     * Damage {@code entity} would take from an explosion of {@code power} at {@code pos}.
     * {@code ignore} is a block that won't be there when it goes off (an anchor blows itself up first); may be null.
     */
    public static float explosionDamage(LivingEntity entity, Vec3 pos, float power, BlockPos ignore) {
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) return 0;
        double size = power * 2.0;
        double distance = Math.sqrt(entity.distanceToSqr(pos)) / size;
        if (distance > 1.0) return 0;
        double impact = (1.0 - distance) * exposure(pos, entity, ignore);
        float damage = (float) ((impact * impact + impact) / 2.0 * 7.0 * size + 1.0);

        if (entity instanceof Player) {
            Difficulty difficulty = mc.level.getDifficulty();
            if (difficulty == Difficulty.PEACEFUL) return 0;
            if (difficulty == Difficulty.EASY) damage = Math.min(damage / 2f + 1f, damage);
            if (difficulty == Difficulty.HARD) damage = damage * 3f / 2f;
        }

        damage = free.minced.compat.Compat.damageAfterAbsorb(entity, damage, mc.level.damageSources().explosion(null, null),
                entity.getArmorValue(), (float) entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS));

        MobEffectInstance resistance = entity.getEffect(Effects.RESISTANCE);
        if (resistance != null) damage = Math.max(damage * (25 - (resistance.getAmplifier() + 1) * 5) / 25f, 0f);

        damage = CombatRules.getDamageAfterMagicAbsorb(damage, protection(entity));
        return Math.max(damage, 0f);
    }

    /** Health left including absorption hearts. */
    public static float health(LivingEntity entity) {
        return entity.getHealth() + entity.getAbsorptionAmount();
    }

    /** Protection points against explosions: 1 per Protection level, 2 per Blast Protection level, capped at 20. */
    private static int protection(LivingEntity entity) {
        int points = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = entity.getItemBySlot(slot);
            for (var entry : Compat.enchantments(stack).entrySet()) {
                String id = entry.getKey();
                if (id.equals("minecraft:protection")) points += entry.getValue();
                else if (id.equals("minecraft:blast_protection")) points += entry.getValue() * 2;
            }
        }
        return Math.min(points, 20);
    }

    /** Vanilla's explosion exposure (share of the hitbox the blast can see), optionally ignoring one block. */
    public static float exposure(Vec3 source, Entity entity, BlockPos ignore) {
        AABB box = entity.getBoundingBox();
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
                    Vec3 point = new Vec3(Mth.lerp(x, box.minX, box.maxX) + offX, Mth.lerp(y, box.minY, box.maxY),
                            Mth.lerp(z, box.minZ, box.maxZ) + offZ);
                    if (!blocked(point, source, ignore)) seen++;
                    total++;
                }
            }
        }
        return total == 0 ? 0 : (float) seen / total;
    }

    private static boolean blocked(Vec3 from, Vec3 to, BlockPos ignore) {
        return BlockGetter.traverseBlocks(from, to, (Object) null, (context, pos) -> {
            if (pos.equals(ignore)) return null;
            VoxelShape shape = mc.level.getBlockState(pos).getCollisionShape(mc.level, pos);
            return shape.clip(from, to, pos) != null ? Boolean.TRUE : null;
        }, context -> Boolean.FALSE);
    }

    // ---------------------------------------------------------------- targets

    /** Nearest valid enemy within {@code range}: not you, not a friend, not a bot, not in creative/spectator. */
    public static LivingEntity findTarget(double range, boolean players, boolean mobs) {
        LivingEntity best = null;
        double bestDistance = range * range;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive() || living instanceof ArmorStand) continue;
            if (living instanceof Player player) {
                if (!players || player.isCreative() || player.isSpectator()) continue;
                if (Minced.getInstance().getPartnerHandler().isFriend(player)) continue;
                if (Minced.getInstance().getModuleHandler().get(AntiBot.class).isEnabled() && AntiBot.isBot(player)) continue;
            } else if (!(mobs && living instanceof Mob)) continue;
            double distance = mc.player.distanceToSqr(living);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = living;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- spots

    /** Can a crystal go on top of {@code base} (obsidian/bedrock, air above, nothing in the way)? */
    public static boolean canPlaceCrystal(BlockPos base, Set<Integer> ignoredCrystals) {
        BlockState state = mc.level.getBlockState(base);
        if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK)) return false;
        BlockPos up = base.above();
        if (!mc.level.isEmptyBlock(up)) return false;
        AABB space = new AABB(up.getX(), up.getY(), up.getZ(), up.getX() + 1, up.getY() + 2, up.getZ() + 1);
        for (Entity entity : mc.level.getEntities(null, space)) {
            if (entity instanceof EndCrystal && ignoredCrystals.contains(entity.getId())) continue;
            if (!entity.isAlive()) continue;
            return false;
        }
        return true;
    }

    /** Where the crystal's explosion happens when placed on {@code base}. */
    public static Vec3 crystalPos(BlockPos base) {
        return new Vec3(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
    }

    /** Right-click on the top face of {@code base}. */
    public static BlockHitResult topFace(BlockPos base) {
        return new BlockHitResult(new Vec3(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5), Direction.UP, base, false);
    }

    /**
     * A click that places a block into {@code pos}: on the face of a solid, non-interactive neighbour.
     * Null if there's no such neighbour or something is in the way.
     */
    public static BlockHitResult placeClick(BlockPos pos, BlockState toPlace) {
        if (!mc.level.getBlockState(pos).canBeReplaced()) return null;
        if (!mc.level.isUnobstructed(toPlace, pos, CollisionContext.empty())) return null;
        BlockHitResult best = null;
        double bestDistance = Double.MAX_VALUE;
        Vec3 eye = mc.player.getEyePosition();
        for (Direction dir : Direction.values()) {
            BlockPos neighbour = pos.relative(dir);
            BlockState state = mc.level.getBlockState(neighbour);
            if (state.canBeReplaced() || !state.isRedstoneConductor(mc.level, neighbour)) continue;
            if (state.getBlock() instanceof BaseEntityBlock || state.is(Blocks.RESPAWN_ANCHOR)) continue; // clicking would open/use it
            Direction side = dir.getOpposite();
            Vec3 hit = Vec3.atCenterOf(neighbour).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
            double distance = eye.distanceToSqr(hit);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = new BlockHitResult(hit, side, neighbour, false);
            }
        }
        return best;
    }

    /** Is the point in reach: within {@code range}, or within {@code wallRange} if a block is in the way. */
    public static boolean inReach(Vec3 point, BlockPos expected, double range, double wallRange) {
        Vec3 eye = mc.player.getEyePosition();
        double distance = eye.distanceToSqr(point);
        if (distance > range * range) return false;
        if (distance <= wallRange * wallRange) return true;
        BlockHitResult hit = mc.level.clip(new ClipContext(eye, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS || (expected != null && hit.getBlockPos().equals(expected));
    }

    // ---------------------------------------------------------------- inventory and clicking

    /** First hotbar slot (0-8) whose item matches, or -1. */
    public static int hotbarSlot(Predicate<ItemStack> matches) {
        for (int i = 0; i < 9; i++) {
            if (matches.test(mc.player.getInventory().getItem(i))) return i;
        }
        return -1;
    }

    public static void select(int slot, boolean keys) {
        if (slot < 0 || slot > 8) return;
        if (keys) KeyPresser.selectHotbar(slot);
        else Compat.setSelectedSlot(mc.player.getInventory(), slot);
    }

    /** Right-clicks a block face: through the use key (aimed at it) or directly. */
    public static void use(BlockHitResult hit, InteractionHand hand, boolean keys) {
        if (keys) {
            KeyPresser.pressUseOn(hit);
            return;
        }
        InteractionResult result = mc.gameMode.useItemOn(mc.player, hand, hit);
        if (result.consumesAction()) free.minced.compat.Compat.swing(mc.player, hand);
    }

    /** Hits an entity: through the attack key (aimed at it) or directly. */
    public static void attack(Entity entity, boolean keys) {
        if (keys) {
            KeyPresser.pressAttackOn(new EntityHitResult(entity));
            return;
        }
        mc.gameMode.attack(mc.player, entity);
        free.minced.compat.Compat.swing(mc.player, InteractionHand.MAIN_HAND);
    }
}
