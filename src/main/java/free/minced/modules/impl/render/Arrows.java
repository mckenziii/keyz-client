package free.minced.modules.impl.render;

import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.framework.color.ClientColors;
import free.minced.framework.font.Fonts;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.combat.AntiBot;
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.awt.*;

@ModuleDescriptor(name = "Arrows", category = ModuleCategory.RENDER)
public class Arrows extends Module {
    private final MultiBoxSetting targets = new MultiBoxSetting("Targets", this, "Players", "Ender Pearl");
    private final NumberSetting sizeScale = new NumberSetting("Size", this, 2.28f, 0.1f, 5f, 0.1);

    private final NumberSetting radiusScale = new NumberSetting("Radius", this, 68, 20, 100, 0.1);

    @Override
    public void onEvent(Event event) {
        if (event instanceof Render2DEvent render2DEvent) {
            float middleW = getAnimatedPosX();
            float middleH = getAnimatedPosY();
            for (Entity ent : mc.world.getEntities()) {
                if (ent instanceof EnderPearlEntity pearl && targets.get("Ender Pearl").isEnabled()) {

                    float yaw = getRotations(pearl) - mc.player.getYaw();
                    render2DEvent.getStack().translate(middleW, middleH);
                    render2DEvent.getStack().rotate(yaw * MathHelper.RADIANS_PER_DEGREE);
                    render2DEvent.getStack().translate(-middleW, -middleH);

                    Color color = ClientColors.getSecondColor();

                    drawTracerPointer(render2DEvent.getContext(), middleW, middleH - radiusScale.getValue().floatValue(),
                            sizeScale.getValue().floatValue() * 5F, color.getRGB());
                    render2DEvent.getStack().translate(middleW, middleH);
                    render2DEvent.getStack().rotate(-yaw * MathHelper.RADIANS_PER_DEGREE);
                    render2DEvent.getStack().translate(-middleW, -middleH);
                    free.minced.framework.render.RenderSystemCompat.setShaderColor(1F, 1F, 1F, 1F);

                    Fonts.SEMI_15.drawCenteredString(render2DEvent.getStack(), String.format("%.1f", mc.player.distanceTo(pearl)) + "m", (float) (Math.sin(Math.toRadians(yaw)) * 50f) + middleW, (float) (middleH - (Math.cos(Math.toRadians(yaw)) * 50f)) - 20, -1);

                }
                if (ent instanceof PlayerEntity player && targets.get("Players").isEnabled()) {
                    if (mc.player == player) continue;
                    if (Minced.getInstance().getModuleHandler().get(AntiBot.class).isEnabled() && AntiBot.isBot(player)) continue;


                    float yaw = getRotations(player) - mc.player.getYaw();
                    render2DEvent.getStack().translate(middleW, middleH);
                    render2DEvent.getStack().rotate(yaw * MathHelper.RADIANS_PER_DEGREE);
                    render2DEvent.getStack().translate(-middleW, -middleH);

                    Color color = Minced.getInstance().getPartnerHandler().isFriend(player) ?
                            new Color(0, 255, 0) : ClientColors.getFirstColor();

                    drawTracerPointer(render2DEvent.getContext(), middleW, middleH - radiusScale.getValue().floatValue(),
                            sizeScale.getValue().floatValue() * 5F, color.darker().getRGB());

                    render2DEvent.getStack().translate(middleW, middleH);
                    render2DEvent.getStack().rotate(-yaw * MathHelper.RADIANS_PER_DEGREE);
                    render2DEvent.getStack().translate(-middleW, -middleH);
                    free.minced.framework.render.RenderSystemCompat.setShaderColor(1F, 1F, 1F, 1F);

                }
            }
        }
    }
    private static double getPrevX(net.minecraft.entity.Entity e) {
        try { return (double) net.minecraft.entity.Entity.class.getDeclaredField("prevX").get(e); } catch (Throwable ex) { return e.getX(); }
    }
    private static double getPrevZ(net.minecraft.entity.Entity e) {
        try { return (double) net.minecraft.entity.Entity.class.getDeclaredField("prevZ").get(e); } catch (Throwable ex) { return e.getZ(); }
    }

    public static float getRotations(Entity entity) {
        if (mc.player == null) return 0;
        double x = interp(entity.getX(), getPrevX(entity)) - interp(mc.player.getX(), getPrevX(mc.player));
        double z = interp(entity.getZ(), getPrevZ(entity)) - interp(mc.player.getZ(), getPrevZ(mc.player));
        return (float) -(Math.atan2(x, z) * (180 / Math.PI));
    }

    public static double interp(double d, double d2) {
        return d2 + (d - d2) * (double) mc.getRenderTickCounter().getTickProgress(false);
    }

    public static void drawTracerPointer(DrawContext matrices, float x, float y, float size, int color) {
        DrawHandler.drawArrow(matrices, x, y, size + 8, new Color(color));
    }

    private float getAnimatedPosX() {
        return mc.getWindow().getScaledWidth() / 2f;
    }

    private float getAnimatedPosY() {
        return mc.getWindow().getScaledHeight() / 2f;
    }
}
