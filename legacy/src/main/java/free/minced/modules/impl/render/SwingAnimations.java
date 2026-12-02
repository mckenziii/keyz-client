package free.minced.modules.impl.render;

import free.minced.Minced;
import free.minced.compat.Compat;
import free.minced.events.EventCollects;
import free.minced.events.impl.render.EventHeldItemRenderer;
import free.minced.compat.MatrixStack;
import free.minced.compat.RotationAxis;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
//? if >=1.12 {
import net.minecraft.client.gui.screen.options.HandOption;
import net.minecraft.util.Hand;
//?}

/**
 * Custom first-person swing poses, and (with {@link ViewModel}) moved/scaled held items. The first-person item is
 * drawn here instead of by vanilla whenever either module is on (MixinHeldItemRenderer): on 1.12.2 per hand like
 * modern Minecraft, on 1.8.9 (one hand, its own item transforms) through {@link #renderFirstPersonItem189}.
 * The poses are built in a KeYZ {@link MatrixStack} and put on OpenGL's matrix for the vanilla item draw.
 * "Slow Animation" lengthens the swing (MixinLivingEntitySwing).
 */
@ModuleDescriptor(name = "SwingAnimations", category = ModuleCategory.RENDER)
public class SwingAnimations extends Module {
    public final ModeSetting mode = new ModeSetting("Mode", this, "Default", "Default", "One", "Two", "Three");

    public final BooleanSetting slowAnimation = new BooleanSetting("Slow Animation", this, false);
    public final NumberSetting slowAnimationSpeed = new NumberSetting("Speed Value", this, 12f, 1, 50, 1, () -> !slowAnimation.isEnabled());

    /** The swing duration in ticks to use instead of vanilla's, or -1 for vanilla's. */
    public int swingDuration() {
        return isEnabled() && slowAnimation.isEnabled() ? slowAnimationSpeed.getValue().intValue() : -1;
    }

    private void renderSwordAnimation(MatrixStack matrices, float swingProgress, float equipProgress, boolean right) {
        switch (mode.getCurrentMode()) {
            case "Default" -> {
                matrices.translate(0.56F, -0.52F, -0.72F);
                applySwingOffset(matrices, right, swingProgress);
            }
            case "One" -> {
                if (swingProgress > 0) {
                    float g = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
                    matrices.translate(0.56F, equipProgress * -0.2f - 0.5F, -0.7F);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -85.0F));
                    matrices.translate(-0.1F, 0.28F, 0.2F);
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-85.0F));
                } else {
                    float n = -0.4f * MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
                    float m = 0.2f * MathHelper.sin(MathHelper.sqrt(swingProgress) * ((float) Math.PI * 2));
                    float f1 = -0.2f * MathHelper.sin(swingProgress * (float) Math.PI);
                    matrices.translate(n, m, f1);
                    applyEquipOffset(matrices, right, equipProgress);
                    applySwingOffset(matrices, right, swingProgress);
                }
            }
            case "Two" -> {
                float g = MathHelper.sin(MathHelper.sqrt(swingProgress) * 3.1415927F);
                applyEquipOffset(matrices, right, 0);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(50f));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-60f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(110f + 20f * g));
            }
            case "Three" -> {
                float g = MathHelper.sin(MathHelper.sqrt(swingProgress) * 3.1415927F);
                applyEquipOffset(matrices, right, 0);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(50f));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-30f * (1f - g) - 30f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(110f));
            }
            default -> {
            }
        }
    }

    /** ViewModel's offset and scale for the item in this arm. */
    private void applyViewModel(MatrixStack matrices, boolean right) {
        ViewModel viewModel = Minced.getInstance().getModuleHandler().get(ViewModel.class);
        if (!viewModel.isEnabled()) return;
        if (right) {
            matrices.translate(viewModel.rightX.getValue().doubleValue(),
                    viewModel.rightY.getValue().doubleValue(),
                    viewModel.rightZ.getValue().doubleValue());
        } else {
            matrices.translate(-viewModel.leftX.getValue().doubleValue(),
                    viewModel.leftY.getValue().doubleValue(),
                    viewModel.leftZ.getValue().doubleValue());
        }
        if (viewModel.customScale.isEnabled()) {
            float scale = viewModel.customScaleValue.getValue().floatValue();
            matrices.scale(scale, scale, scale);
        }
    }

    //? if >=1.12 {
    /**
     * Draws one hand's item in first person (replaces HeldItemRenderer's per-hand item drawing; maps are left to
     * vanilla). Arguments as vanilla's: equipProgress is 0 when fully raised.
     */
    public void renderFirstPersonItem(HeldItemRenderer renderer, AbstractClientPlayerEntity player, float tickDelta, float pitch,
                                      Hand hand, float swingProgress, ItemStack item, float equipProgress) {
        boolean mainHand = hand == Hand.MAIN_HAND;
        HandOption arm = mainHand ? player.getDurability() : player.getDurability().method_13037();
        boolean right = arm == HandOption.RIGHT;
        MatrixStack matrices = new MatrixStack();

        applyViewModel(matrices, right);

        if (player.isUsingItem() && player.getItemUseTimeLeft() > 0 && player.getActiveHand() == hand) {
            int l = right ? 1 : -1;
            switch (item.getUseAction()) {
                case NONE:
                case BLOCK:
                    this.applyEquipOffset(matrices, right, equipProgress);
                    break;
                case EAT:
                case DRINK:
                    this.applyEatOrDrinkTransformation(matrices, tickDelta, right, item, player.getItemUseTimeLeft());
                    this.applyEquipOffset(matrices, right, equipProgress);
                    break;
                case BOW:
                    this.applyEquipOffset(matrices, right, equipProgress);
                    matrices.translate((float) l * -0.2785682F, 0.18344387F, 0.15731531F);
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-13.935F));
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) l * 35.3F));
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) l * -9.785F));
                    float mx = (float) Compat.useDuration(item, player) - ((float) player.getItemUseTimeLeft() - tickDelta + 1.0F);
                    float fxx = mx / 20.0F;
                    fxx = (fxx * fxx + fxx * 2.0F) / 3.0F;
                    if (fxx > 1.0F) {
                        fxx = 1.0F;
                    }

                    if (fxx > 0.1F) {
                        float gx = MathHelper.sin((mx - 0.1F) * 1.3F);
                        float h = fxx - 0.1F;
                        float j = gx * h;
                        matrices.translate(j * 0.0F, j * 0.004F, j * 0.0F);
                    }

                    matrices.translate(fxx * 0.0F, fxx * 0.0F, fxx * 0.04F);
                    matrices.scale(1.0F, 1.0F, 1.0F + fxx * 0.2F);
                    matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees((float) l * 45.0F));
                    break;
                default:
                    this.applyEquipOffset(matrices, right, equipProgress);
            }
        } else if (right && this.isEnabled()) {
            renderSwordAnimation(matrices, swingProgress, equipProgress, true);
        } else {
            float n = -0.4F * MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
            float mxx = 0.2F * MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) (Math.PI * 2));
            float fxxx = -0.2F * MathHelper.sin(swingProgress * (float) Math.PI);
            int o = right ? 1 : -1;
            matrices.translate((float) o * n, mxx, fxxx);
            this.applyEquipOffset(matrices, right, equipProgress);
            this.applySwingOffset(matrices, right, swingProgress);
        }

        EventCollects.call(new EventHeldItemRenderer(hand, item, equipProgress, matrices));

        matrices.applyToGl();
        renderer.method_12333(player, item,
                right ? ModelTransformation.Mode.FIRST_PERSON_RIGHT_HAND : ModelTransformation.Mode.FIRST_PERSON_LEFT_HAND, !right);
        matrices.restoreGl();
    }
    //?} else {
    /*/^*
     * Draws the held item in first person (replaces the item part of 1.8.9's HeldItemRenderer.renderArmHoldingItem,
     * after its camera/lighting setup; maps are left to vanilla). equipProgress is 0 when fully raised.
     * Modern swing poses are built for 1.9+ item transforms; 1.8.9 turns the item 45 degrees and scales it by 0.4
     * itself, so the custom poses get that added (vanilla's own 1.8.9 poses are used for eating, blocking and bows).
     ^/
    public void renderFirstPersonItem189(HeldItemRenderer renderer, AbstractClientPlayerEntity player, float tickDelta,
                                         float swingProgress, ItemStack item, float equipProgress) {
        MatrixStack matrices = new MatrixStack();

        applyViewModel(matrices, true);

        if (player.getItemUseTicks() > 0) {
            switch (item.getUseAction()) {
                case EAT:
                case DRINK:
                    applyEatOrDrinkTransformation189(matrices, player, tickDelta, item);
                    applyEquipAndSwingOffset189(matrices, equipProgress, 0.0F);
                    break;
                case BLOCK:
                    applyEquipAndSwingOffset189(matrices, equipProgress, 0.0F);
                    matrices.translate(-0.5F, 0.2F, 0.0F);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(30.0F));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-80.0F));
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(60.0F));
                    break;
                case BOW:
                    applyEquipAndSwingOffset189(matrices, equipProgress, 0.0F);
                    applyBowTransformation189(matrices, player, tickDelta, item);
                    break;
                default:
                    applyEquipAndSwingOffset189(matrices, equipProgress, 0.0F);
            }
        } else if (this.isEnabled()) {
            renderSwordAnimation(matrices, swingProgress, equipProgress, true);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45.0F));
            matrices.scale(0.4F, 0.4F, 0.4F);
        } else {
            float f = -0.4F * MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
            float g = 0.2F * MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI * 2.0F);
            float h = -0.2F * MathHelper.sin(swingProgress * (float) Math.PI);
            matrices.translate(f, g, h);
            applyEquipAndSwingOffset189(matrices, equipProgress, swingProgress);
        }

        EventCollects.call(new EventHeldItemRenderer(item, equipProgress, matrices));

        matrices.applyToGl();
        renderer.renderItem(player, item, ModelTransformation.Mode.FIRST_PERSON);
        matrices.restoreGl();
    }

    private static void applyEquipAndSwingOffset189(MatrixStack matrices, float equipProgress, float swingProgress) {
        matrices.translate(0.56F, -0.52F, -0.71999997F);
        matrices.translate(0.0F, equipProgress * -0.6F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45.0F));
        float f = MathHelper.sin(swingProgress * swingProgress * (float) Math.PI);
        float g = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(f * -20.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(g * -20.0F));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -80.0F));
        matrices.scale(0.4F, 0.4F, 0.4F);
    }

    private static void applyEatOrDrinkTransformation189(MatrixStack matrices, AbstractClientPlayerEntity player, float tickDelta, ItemStack item) {
        float f = player.getItemUseTicks() - tickDelta + 1.0F;
        float g = f / Compat.useDuration(item, player);
        float h = MathHelper.abs(MathHelper.cos(f / 4.0F * (float) Math.PI) * 0.1F);
        if (g >= 0.8F) {
            h = 0.0F;
        }

        matrices.translate(0.0F, h, 0.0F);
        float i = 1.0F - (float) Math.pow(g, 27.0);
        matrices.translate(i * 0.6F, i * -0.5F, i * 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 90.0F));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(i * 10.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(i * 30.0F));
    }

    private static void applyBowTransformation189(MatrixStack matrices, AbstractClientPlayerEntity player, float tickDelta, ItemStack item) {
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-18.0F));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-12.0F));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-8.0F));
        matrices.translate(-0.9F, 0.2F, 0.0F);
        float f = Compat.useDuration(item, player) - (player.getItemUseTicks() - tickDelta + 1.0F);
        float g = f / 20.0F;
        g = (g * g + g * 2.0F) / 3.0F;
        if (g > 1.0F) {
            g = 1.0F;
        }

        if (g > 0.1F) {
            float h = MathHelper.sin((f - 0.1F) * 1.3F);
            float i = g - 0.1F;
            float j = h * i;
            matrices.translate(j * 0.0F, j * 0.01F, j * 0.0F);
        }

        matrices.translate(g * 0.0F, g * 0.0F, g * 0.1F);
        matrices.scale(1.0F, 1.0F, 1.0F + g * 0.2F);
    }
    *///?}

    private void applyEatOrDrinkTransformation(MatrixStack matrices, float tickDelta, boolean right, ItemStack stack, int useTimeLeft) {
        float f = (float) useTimeLeft - tickDelta + 1.0F;
        float g = f / (float) Compat.useDuration(stack, mc.player);
        if (g < 0.8F) {
            float h = MathHelper.abs(MathHelper.cos(f / 4.0F * (float) Math.PI) * 0.1F);
            matrices.translate(0.0F, h, 0.0F);
        }

        float h = 1.0F - (float) Math.pow(g, 27.0);
        int i = right ? 1 : -1;
        matrices.translate(h * 0.6F * (float) i, h * -0.5F, h * 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) i * h * 90.0F));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(h * 10.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) i * h * 30.0F));
    }

    private void applyEquipOffset(MatrixStack matrices, boolean right, float equipProgress) {
        int i = right ? 1 : -1;
        matrices.translate((float) i * 0.56F, -0.52F + equipProgress * -0.6F, -0.72F);
    }

    private void applySwingOffset(MatrixStack matrices, boolean right, float swingProgress) {
        int i = right ? 1 : -1;
        float f = MathHelper.sin(swingProgress * swingProgress * (float) Math.PI);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) i * (45.0F + f * -20.0F)));
        float g = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) i * g * -20.0F));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -80.0F));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) i * -45.0F));
    }
}
