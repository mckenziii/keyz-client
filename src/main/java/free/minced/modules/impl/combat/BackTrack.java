package free.minced.modules.impl.combat;


import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.render.CameraCompat;
import free.minced.framework.render.RenderSystemCompat;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.helpers.IEntityLiving;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.NumberSetting;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;

import static free.minced.framework.render.DrawHandler.endRender;
import static free.minced.framework.render.DrawHandler.setupRender;

@ModuleDescriptor(name = "BackTrack", category = ModuleCategory.COMBAT)
public class BackTrack extends Module {
    public final BooleanSetting draw = new BooleanSetting("Draw", this, false);

    public final NumberSetting maxValue = new NumberSetting("Max Value", this, 5, 1, 10, 1);

    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent) {

            for (Entity player1 : mc.world.getEntities()) {
                if (player1 instanceof IEntityLiving player) {
                    if (player == mc.player) continue;
                    if (player.getBackTrack().size() > maxValue.getValue().intValue()) {
                        player.getBackTrack().remove(0);
                    }
                }
            }
        }

        if (e instanceof Render3DEvent event) {
            if (!draw.isEnabled()) return;
            for (Entity entity : mc.world.getEntities()) {
                if (entity instanceof IEntityLiving player && Math.hypot(entity.getVelocity().x, entity.getVelocity().z) > 0) {
                    if (player == mc.player) continue;

                    for (Position position : ((IEntityLiving) entity).getBackTrack()) {
                        Vec3d pos = position.getPos();

                        Object cameraObj = mc.getEntityRenderDispatcher().camera;
                        Vec3d cameraPos = CameraCompat.getPos(cameraObj);
                        double x = pos.x - cameraPos.x;
                        double y = pos.y - cameraPos.y;
                        double z = pos.z - cameraPos.z;

                        MatrixStack stack = event.getStack();
                        stack.push();
                        setupRender();
                        RenderSystemCompat.disableCull();

                        float width = entity.getWidth() / 2.0f;
                        float height = entity.getHeight();

                        BufferBuilder BUILDER = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

                        // Bottom
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) y, (float) (z - width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) y, (float) (z - width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) y, (float) (z + width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) y, (float) (z + width)).color(255, 255, 255, 100);

                        // Top
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) (y + height), (float) (z - width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) (y + height), (float) (z - width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) (y + height), (float) (z + width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) (y + height), (float) (z + width)).color(255, 255, 255, 100);

                        // Sides
                        // Front
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) y, (float) (z - width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) y, (float) (z - width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) (y + height), (float) (z - width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) (y + height), (float) (z - width)).color(255, 255, 255, 100);

                        // Back
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) y, (float) (z + width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) y, (float) (z + width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) (y + height), (float) (z + width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) (y + height), (float) (z + width)).color(255, 255, 255, 100);

                        // Left
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) y, (float) (z - width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) y, (float) (z + width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) (y + height), (float) (z + width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x - width), (float) (y + height), (float) (z - width)).color(255, 255, 255, 100);

                        // Right
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) y, (float) (z - width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) y, (float) (z + width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) (y + height), (float) (z + width)).color(255, 255, 255, 100);
                        BUILDER.vertex(stack.peek().getPositionMatrix(), (float) (x + width), (float) (y + height), (float) (z - width)).color(255, 255, 255, 100);

                        free.minced.framework.render.RendererCompat.draw(BUILDER.end());
                        RenderSystemCompat.enableCull();
                        endRender();
                        stack.pop();
                    }
                }
            }
        }


    }

    @Getter
    @AllArgsConstructor
    public static class Position {
        private final Vec3d pos;
        private final long time;
    }
}
