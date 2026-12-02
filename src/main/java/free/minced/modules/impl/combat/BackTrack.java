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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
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

            for (Entity player1 : mc.level.entitiesForRendering()) {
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
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (entity instanceof IEntityLiving player && Math.hypot(entity.getDeltaMovement().x, entity.getDeltaMovement().z) > 0) {
                    if (player == mc.player) continue;

                    for (Position position : ((IEntityLiving) entity).getBackTrack()) {
                        Vec3 pos = position.getPos();

                        Object cameraObj = mc.getEntityRenderDispatcher().camera;
                        Vec3 cameraPos = CameraCompat.getPos(cameraObj);
                        double x = pos.x - cameraPos.x;
                        double y = pos.y - cameraPos.y;
                        double z = pos.z - cameraPos.z;

                        PoseStack stack = event.getStack();
                        stack.pushPose();
                        setupRender();
                        RenderSystemCompat.disableCull();

                        float width = entity.getBbWidth() / 2.0f;
                        float height = entity.getBbHeight();

                        BufferBuilder BUILDER = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

                        // Bottom
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) y, (float) (z - width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) y, (float) (z - width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) y, (float) (z + width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) y, (float) (z + width)).setColor(255, 255, 255, 100);

                        // Top
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) (y + height), (float) (z - width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) (y + height), (float) (z - width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) (y + height), (float) (z + width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) (y + height), (float) (z + width)).setColor(255, 255, 255, 100);

                        // Sides
                        // Front
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) y, (float) (z - width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) y, (float) (z - width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) (y + height), (float) (z - width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) (y + height), (float) (z - width)).setColor(255, 255, 255, 100);

                        // Back
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) y, (float) (z + width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) y, (float) (z + width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) (y + height), (float) (z + width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) (y + height), (float) (z + width)).setColor(255, 255, 255, 100);

                        // Left
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) y, (float) (z - width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) y, (float) (z + width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) (y + height), (float) (z + width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x - width), (float) (y + height), (float) (z - width)).setColor(255, 255, 255, 100);

                        // Right
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) y, (float) (z - width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) y, (float) (z + width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) (y + height), (float) (z + width)).setColor(255, 255, 255, 100);
                        BUILDER.addVertex(stack.last().pose(), (float) (x + width), (float) (y + height), (float) (z - width)).setColor(255, 255, 255, 100);

                        free.minced.framework.render.RendererCompat.draw(BUILDER.buildOrThrow());
                        RenderSystemCompat.enableCull();
                        endRender();
                        stack.popPose();
                    }
                }
            }
        }


    }

    @Getter
    @AllArgsConstructor
    public static class Position {
        private final Vec3 pos;
        private final long time;
    }
}
