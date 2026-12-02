package free.minced.modules.impl.render;

import free.minced.events.Event;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.color.ClientColors;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;

import net.minecraft.block.Blocks;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.EggItem;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.item.ExperienceBottleItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.LingeringPotionItem;
import net.minecraft.item.SnowballItem;
import net.minecraft.item.SplashPotionItem;
import net.minecraft.item.TridentItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import free.minced.primary.game.EnchantmentHandler;


@ModuleDescriptor(name = "Trajectories", category = ModuleCategory.RENDER)
public class Trajectories extends Module {
    private boolean isThrowable(Item item) {
        return item instanceof EnderPearlItem || item instanceof TridentItem || item instanceof ExperienceBottleItem || item instanceof SnowballItem || item instanceof EggItem || item instanceof SplashPotionItem || item instanceof LingeringPotionItem;
    }

    private float getDistance(Item item) {
        return item instanceof BowItem ? 1.0f : 0.4f;
    }

    private float getThrowVelocity(Item item) {
        if (item instanceof SplashPotionItem || item instanceof LingeringPotionItem) return 0.5f;
        if (item instanceof ExperienceBottleItem) return 0.59f;
        if (item instanceof TridentItem) return 2f;
        return 1.5f;
    }

    private int getThrowPitch(Item item) {
        if (item instanceof SplashPotionItem || item instanceof LingeringPotionItem || item instanceof ExperienceBottleItem)
            return 20;
        return 0;
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof Render3DEvent event1) {
            onRender3D(event1.getStack());
        }
    }

    public void onRender3D(MatrixStack stack) {
        if (mc.options.hudHidden) return;
        if (mc.player == null || mc.world == null || !mc.options.getPerspective().isFirstPerson())
            return;
        
        Hand hand;

        ItemStack mainHand = mc.player.getMainHandStack();
        ItemStack offHand = mc.player.getOffHandStack();

        // Проверяем что игрок держит предмет И использует его (натягивает лук или готовится бросить)
        if (mainHand.getItem() instanceof BowItem || mainHand.getItem() instanceof CrossbowItem || isThrowable(mainHand.getItem())) {
            hand = Hand.MAIN_HAND;
            // Для лука - только когда натягивает
            if (mainHand.getItem() instanceof BowItem && !mc.player.isUsingItem()) return;
            // only the trident charges; pearls, snowballs, eggs, potions and XP bottles are thrown instantly
            if (mainHand.getItem() instanceof TridentItem && !mc.player.isUsingItem()) return;
        } else if (offHand.getItem() instanceof BowItem || offHand.getItem() instanceof CrossbowItem || isThrowable(offHand.getItem())) {
            hand = Hand.OFF_HAND;
            // Для лука - только когда натягивает
            if (offHand.getItem() instanceof BowItem && !mc.player.isUsingItem()) return;
            if (offHand.getItem() instanceof TridentItem && !mc.player.isUsingItem()) return;
        } else return;

        boolean prev_bob = mc.options.getBobView().getValue();
        mc.options.getBobView().setValue(false);
        if ((mainHand.getItem() instanceof CrossbowItem && EnchantmentHandler.getLevel(Enchantments.MULTISHOT, mainHand) != 0) ||
                (mainHand.getItem() instanceof CrossbowItem && EnchantmentHandler.getLevel(Enchantments.MULTISHOT, mainHand) != 0)) {

            calcTrajectory(hand == Hand.OFF_HAND ? offHand.getItem() : mainHand.getItem(), mc.player.getYaw() - 10);
            calcTrajectory(hand == Hand.OFF_HAND ? offHand.getItem() : mainHand.getItem(), mc.player.getYaw());
            calcTrajectory(hand == Hand.OFF_HAND ? offHand.getItem() : mainHand.getItem(), mc.player.getYaw() + 10);

        } else calcTrajectory(hand == Hand.OFF_HAND ? offHand.getItem() : mainHand.getItem(), mc.player.getYaw());
        mc.options.getBobView().setValue(prev_bob);
    }

    private double getPrev(net.minecraft.entity.Entity e, String field, double fallback) {
        return free.minced.primary.math.MathHandler.getPrev(e, field, fallback);
    }
    private void calcTrajectory(Item item, float yaw) {
        double x = DrawHandler.interpolate(getPrev(mc.player, "prevX", mc.player.getX()), mc.player.getX(), mc.getRenderTickCounter().getTickProgress(false));
        double y = DrawHandler.interpolate(getPrev(mc.player, "prevY", mc.player.getY()), mc.player.getY(), mc.getRenderTickCounter().getTickProgress(false));
        double z = DrawHandler.interpolate(getPrev(mc.player, "prevZ", mc.player.getZ()), mc.player.getZ(), mc.getRenderTickCounter().getTickProgress(false));

        y = y + mc.player.getEyeHeight(mc.player.getPose()) - 0.1000000014901161;

        if (item == mc.player.getMainHandStack().getItem()) {
            x = x - MathHelper.cos(yaw / 180.0f * 3.1415927f) * 0.16f;
            z = z - MathHelper.sin(yaw / 180.0f * 3.1415927f) * 0.16f;
        } else {
            x = x + MathHelper.cos(yaw / 180.0f * 3.1415927f) * 0.16f;
            z = z + MathHelper.sin(yaw / 180.0f * 3.1415927f) * 0.16f;
        }

        final float maxDist = getDistance(item);
        double motionX = -MathHelper.sin(yaw / 180.0f * 3.1415927f) * MathHelper.cos(mc.player.getPitch() / 180.0f * 3.1415927f) * maxDist;
        double motionY = -MathHelper.sin((mc.player.getPitch() - getThrowPitch(item)) / 180.0f * 3.141593f) * maxDist;
        double motionZ = MathHelper.cos(yaw / 180.0f * 3.1415927f) * MathHelper.cos(mc.player.getPitch() / 180.0f * 3.1415927f) * maxDist;
        float power = mc.player.getItemUseTime() / 20.0f;
        power = (power * power + power * 2.0f) / 3.0f;
        if (power > 1.0f) {
            power = 1.0f;
        }
        final float distance = MathHelper.sqrt((float) (motionX * motionX + motionY * motionY + motionZ * motionZ));
        motionX /= distance;
        motionY /= distance;
        motionZ /= distance;

        final float pow = (item instanceof BowItem ? (power * 2.0f) : item instanceof CrossbowItem ? (2.2f) : 1.0f) * getThrowVelocity(item);

        motionX *= pow;
        motionY *= pow;
        motionZ *= pow;
        if (!mc.player.isOnGround())
            motionY += mc.player.getVelocity().getY();


        Vec3d lastPos;
        for (int i = 0; i < 300; i++) {
            lastPos = new Vec3d(x, y, z);
            x += motionX;
            y += motionY;
            z += motionZ;
            if (mc.world.getBlockState(new BlockPos((int) x, (int) y, (int) z)).getBlock() == Blocks.WATER) {
                motionX *= 0.8;
                motionY *= 0.8;
                motionZ *= 0.8;
            } else {
                motionX *= 0.99;
                motionY *= 0.99;
                motionZ *= 0.99;
            }

            if (item instanceof BowItem) motionY -= 0.05000000074505806;
            else if (mc.player.getMainHandStack().getItem() instanceof CrossbowItem) motionY -= 0.05000000074505806;
            else motionY -= 0.03f;


            Vec3d pos = new Vec3d(x, y, z);

            for (Entity ent : mc.world.getEntities()) {
                if (ent instanceof ArrowEntity || ent.equals(mc.player)) continue;
                if (ent.getBoundingBox().intersects(new Box(x - 0.3, y - 0.3, z - 0.3, x + 0.3, y + 0.3, z + 0.3))) {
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

            BlockHitResult bhr = mc.world.raycast(new RaycastContext(lastPos, pos, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, mc.player));
            if (bhr != null && bhr.getType() == HitResult.Type.BLOCK) {
                DrawHandler.OUTLINE_SIDE_QUEUE.add(new DrawHandler.OutlineSideAction(
                        new Box(bhr.getBlockPos()), getTheme().getAccentColor(i * 10, i * 10), 2f, bhr.getSide()
                ));




                break;
            }

            if (y <= -65) break;
            if (motionX == 0 && motionY == 0 && motionZ == 0) continue;

            DrawHandler.drawLine(lastPos, pos, ClientColors.getFirstColor());
        }
    }
}
