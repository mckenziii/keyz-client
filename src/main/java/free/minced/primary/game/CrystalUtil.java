package free.minced.primary.game;

import free.minced.Minced;
import free.minced.modules.impl.combat.AntiBot;
import free.minced.primary.IHolder;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.Difficulty;
import net.minecraft.world.RaycastContext;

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
    public static float explosionDamage(LivingEntity entity, Vec3d pos, float power, BlockPos ignore) {
        if (entity instanceof PlayerEntity player && (player.isCreative() || player.isSpectator())) return 0;
        double size = power * 2.0;
        double distance = Math.sqrt(entity.squaredDistanceTo(pos)) / size;
        if (distance > 1.0) return 0;
        double impact = (1.0 - distance) * exposure(pos, entity, ignore);
        float damage = (float) ((impact * impact + impact) / 2.0 * 7.0 * size + 1.0);

        if (entity instanceof PlayerEntity) {
            Difficulty difficulty = mc.world.getDifficulty();
            if (difficulty == Difficulty.PEACEFUL) return 0;
            if (difficulty == Difficulty.EASY) damage = Math.min(damage / 2f + 1f, damage);
            if (difficulty == Difficulty.HARD) damage = damage * 3f / 2f;
        }

        damage = DamageUtil.getDamageLeft(entity, damage, mc.world.getDamageSources().explosion(null, null),
                entity.getArmor(), (float) entity.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS));

        StatusEffectInstance resistance = entity.getStatusEffect(StatusEffects.RESISTANCE);
        if (resistance != null) damage = Math.max(damage * (25 - (resistance.getAmplifier() + 1) * 5) / 25f, 0f);

        damage = DamageUtil.getInflictedDamage(damage, protection(entity));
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
            ItemStack stack = entity.getEquippedStack(slot);
            for (var entry : stack.getEnchantments().getEnchantmentEntries()) {
                String id = entry.getKey().getKey().map(key -> key.getValue().toString()).orElse("");
                if (id.equals("minecraft:protection")) points += entry.getIntValue();
                else if (id.equals("minecraft:blast_protection")) points += entry.getIntValue() * 2;
            }
        }
        return Math.min(points, 20);
    }

    /** Vanilla's explosion exposure (share of the hitbox the blast can see), optionally ignoring one block. */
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
                    Vec3d point = new Vec3d(MathHelper.lerp(x, box.minX, box.maxX) + offX, MathHelper.lerp(y, box.minY, box.maxY),
                            MathHelper.lerp(z, box.minZ, box.maxZ) + offZ);
                    if (!blocked(point, source, ignore)) seen++;
                    total++;
                }
            }
        }
        return total == 0 ? 0 : (float) seen / total;
    }

    private static boolean blocked(Vec3d from, Vec3d to, BlockPos ignore) {
        return BlockView.raycast(from, to, (Object) null, (context, pos) -> {
            if (pos.equals(ignore)) return null;
            VoxelShape shape = mc.world.getBlockState(pos).getCollisionShape(mc.world, pos);
            return shape.raycast(from, to, pos) != null ? Boolean.TRUE : null;
        }, context -> Boolean.FALSE);
    }

    // ---------------------------------------------------------------- targets

    /** Nearest valid enemy within {@code range}: not you, not a friend, not a bot, not in creative/spectator. */
    public static LivingEntity findTarget(double range, boolean players, boolean mobs) {
        LivingEntity best = null;
        double bestDistance = range * range;
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive() || living instanceof ArmorStandEntity) continue;
            if (living instanceof PlayerEntity player) {
                if (!players || player.isCreative() || player.isSpectator()) continue;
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

    /** Can a crystal go on top of {@code base} (obsidian/bedrock, air above, nothing in the way)? */
    public static boolean canPlaceCrystal(BlockPos base, Set<Integer> ignoredCrystals) {
        BlockState state = mc.world.getBlockState(base);
        if (!state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK)) return false;
        BlockPos up = base.up();
        if (!mc.world.isAir(up)) return false;
        Box space = new Box(up.getX(), up.getY(), up.getZ(), up.getX() + 1, up.getY() + 2, up.getZ() + 1);
        for (Entity entity : mc.world.getOtherEntities(null, space)) {
            if (entity instanceof EndCrystalEntity && ignoredCrystals.contains(entity.getId())) continue;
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
        return new BlockHitResult(new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5), Direction.UP, base, false);
    }

    /**
     * A click that places a block into {@code pos}: on the face of a solid, non-interactive neighbour.
     * Null if there's no such neighbour or something is in the way.
     */
    public static BlockHitResult placeClick(BlockPos pos, BlockState toPlace) {
        if (!mc.world.getBlockState(pos).isReplaceable()) return null;
        if (!mc.world.canPlace(toPlace, pos, ShapeContext.absent())) return null;
        BlockHitResult best = null;
        double bestDistance = Double.MAX_VALUE;
        Vec3d eye = mc.player.getEyePos();
        for (Direction dir : Direction.values()) {
            BlockPos neighbour = pos.offset(dir);
            BlockState state = mc.world.getBlockState(neighbour);
            if (state.isReplaceable() || !state.isSolidBlock(mc.world, neighbour)) continue;
            if (state.getBlock() instanceof BlockWithEntity || state.isOf(Blocks.RESPAWN_ANCHOR)) continue; // clicking would open/use it
            Direction side = dir.getOpposite();
            Vec3d hit = Vec3d.ofCenter(neighbour).add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5);
            double distance = eye.squaredDistanceTo(hit);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = new BlockHitResult(hit, side, neighbour, false);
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
        BlockHitResult hit = mc.world.raycast(new RaycastContext(eye, point, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS || (expected != null && hit.getBlockPos().equals(expected));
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
        else mc.player.getInventory().setSelectedSlot(slot);
    }

    /** Right-clicks a block face: through the use key (aimed at it) or directly. */
    public static void use(BlockHitResult hit, Hand hand, boolean keys) {
        if (keys) {
            KeyPresser.pressUseOn(hit);
            return;
        }
        ActionResult result = mc.interactionManager.interactBlock(mc.player, hand, hit);
        if (result.isAccepted()) mc.player.swingHand(hand);
    }

    /** Hits an entity: through the attack key (aimed at it) or directly. */
    public static void attack(Entity entity, boolean keys) {
        if (keys) {
            KeyPresser.pressAttackOn(new EntityHitResult(entity));
            return;
        }
        mc.interactionManager.attackEntity(mc.player, entity);
        mc.player.swingHand(Hand.MAIN_HAND);
    }
}
