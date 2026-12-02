package free.minced.modules.impl.render;

import free.minced.compat.Compat;
import free.minced.events.Event;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.color.ClientColors;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.EggItem;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.item.ExperienceBottleItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SnowballItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
//? if >=1.12 {
import net.minecraft.item.LingeringPotionItem;
import net.minecraft.item.SplashPotionItem;
//?} else {
/*import net.minecraft.item.PotionItem;
*///?}

/**
 * Draws where a drawn bow's arrow, or a pearl, snowball, egg, splash potion or XP bottle you're holding, would fly
 * and land, and outlines what it would hit. (Crossbows and tridents are 1.13+/1.14+, so they're not here; 1.8.9 has
 * no offhand.) The flight is simulated with the old game's projectile physics.
 */
@ModuleDescriptor(name = "Trajectories", category = ModuleCategory.RENDER)
public class Trajectories extends Module {

    private enum Kind {
        ARROW(3.0f, 0.05, 0),
        THROWABLE(1.5f, 0.03, 0),
        POTION(0.5f, 0.05, 20),
        XP_BOTTLE(0.7f, 0.07, 20);

        final float velocity;
        final double gravity;
        final int pitchOffset;

        Kind(float velocity, double gravity, int pitchOffset) {
            this.velocity = velocity;
            this.gravity = gravity;
            this.pitchOffset = pitchOffset;
        }
    }

    /** What a stack throws, or null if it isn't a bow or throwable. */
    private static Kind kindOf(ItemStack stack) {
        if (Compat.isEmpty(stack)) return null;
        Item item = stack.getItem();
        if (item instanceof BowItem) return Kind.ARROW;
        if (item instanceof EnderPearlItem || item instanceof SnowballItem || item instanceof EggItem) return Kind.THROWABLE;
        if (item instanceof ExperienceBottleItem) return Kind.XP_BOTTLE;
        //? if >=1.12 {
        if (item instanceof SplashPotionItem || item instanceof LingeringPotionItem) return Kind.POTION;
        //?} else
        /*if (item instanceof PotionItem && PotionItem.isThrowable(stack.getData())) return Kind.POTION;*/
        return null;
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof Render3DEvent) {
            onRender3D();
        }
    }

    public void onRender3D() {
        if (mc.player == null || mc.world == null || mc.options.hudHidden || mc.options.perspective != 0) return;

        ItemStack mainHand = Compat.mainHand(mc.player);
        ItemStack offHand = Compat.offHand(mc.player);
        Kind kind = kindOf(mainHand);
        boolean offhand = false;
        if (kind == null) {
            kind = kindOf(offHand);
            offhand = true;
        }
        if (kind == null) return;
        // the bow only while you draw it; pearls, snowballs, eggs, potions and XP bottles are thrown instantly
        if (kind == Kind.ARROW && !mc.player.isUsingItem()) return;

        calcTrajectory(kind, offhand, mc.player.getYaw());
    }

    private void calcTrajectory(Kind kind, boolean offhand, float yaw) {
        float delta = Compat.partialTick(false);
        double x = DrawHandler.interpolate(mc.player.prevTickX, mc.player.getX(), delta);
        double y = DrawHandler.interpolate(mc.player.prevTickY, mc.player.getY(), delta);
        double z = DrawHandler.interpolate(mc.player.prevTickZ, mc.player.getZ(), delta);

        y = y + mc.player.getEyeHeight() - 0.1000000014901161;

        if (!offhand) {
            x = x - MathHelper.cos(yaw / 180.0f * 3.1415927f) * 0.16f;
            z = z - MathHelper.sin(yaw / 180.0f * 3.1415927f) * 0.16f;
        } else {
            x = x + MathHelper.cos(yaw / 180.0f * 3.1415927f) * 0.16f;
            z = z + MathHelper.sin(yaw / 180.0f * 3.1415927f) * 0.16f;
        }

        float pitch = mc.player.getPitch();
        double motionX = -MathHelper.sin(yaw / 180.0f * 3.1415927f) * MathHelper.cos(pitch / 180.0f * 3.1415927f);
        double motionY = -MathHelper.sin((pitch - kind.pitchOffset) / 180.0f * 3.141593f);
        double motionZ = MathHelper.cos(yaw / 180.0f * 3.1415927f) * MathHelper.cos(pitch / 180.0f * 3.1415927f);
        final float distance = MathHelper.sqrt((float) (motionX * motionX + motionY * motionY + motionZ * motionZ));
        motionX /= distance;
        motionY /= distance;
        motionZ /= distance;

        float pow = kind.velocity;
        if (kind == Kind.ARROW) {
            float power = mc.player.getItemUseTime() / 20.0f;
            power = (power * power + power * 2.0f) / 3.0f;
            if (power > 1.0f) power = 1.0f;
            pow *= power;
        }

        motionX *= pow;
        motionY *= pow;
        motionZ *= pow;
        //? if >=1.12 {
        // 1.9+ projectiles take on the thrower's vertical motion while airborne
        if (!mc.player.isOnGround())
            motionY += mc.player.getVelocity().y;
        //?}

        Vec3d lastPos;
        for (int i = 0; i < 300; i++) {
            lastPos = new Vec3d(x, y, z);
            x += motionX;
            y += motionY;
            z += motionZ;
            //? if >=1.12 {
            boolean inWater = mc.world.getBlockState(new BlockPos(x, y, z)).getMaterial() == Material.WATER;
            //?} else
            /*boolean inWater = mc.world.getBlockState(new BlockPos(x, y, z)).getBlock().getMaterial() == Material.WATER;*/
            double drag = inWater ? 0.8 : 0.99;
            motionX *= drag;
            motionY *= drag;
            motionZ *= drag;
            motionY -= kind.gravity;

            Vec3d pos = new Vec3d(x, y, z);

            Box near = new Box(x - 0.3, y - 0.3, z - 0.3, x + 0.3, y + 0.3, z + 0.3);
            for (Entity ent : mc.world.getEntities()) {
                if (ent instanceof AbstractArrowEntity || ent == mc.player) continue;
                if (ent.getBoundingBox().intersects(near)) {
                    DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(
                            ent.getBoundingBox(),
                            getTheme().getAccentColor(i * 10, i * 10),
                            2f));
                    DrawHandler.FILLED_QUEUE.add(new DrawHandler.FillAction(
                            ent.getBoundingBox(), getTheme().getAccentColor(i * 100, i * 100)
                    ));
                    break;
                }
            }

            BlockHitResult bhr = Compat.raycastBlocks(lastPos, pos, false);
            if (bhr.getType() == BlockHitResult.Type.BLOCK) {
                BlockPos hitPos = bhr.getBlockPos();
                DrawHandler.OUTLINE_SIDE_QUEUE.add(new DrawHandler.OutlineSideAction(
                        new Box(hitPos, hitPos.add(1, 1, 1)), getTheme().getAccentColor(i * 10, i * 10), 2f, bhr.getSide()
                ));
                break;
            }

            if (y <= -65) break;
            if (motionX == 0 && motionY == 0 && motionZ == 0) continue;

            DrawHandler.drawLine(lastPos, pos, ClientColors.getFirstColor());
        }
    }
}
