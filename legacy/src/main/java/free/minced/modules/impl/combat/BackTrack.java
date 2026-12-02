package free.minced.modules.impl.combat;

import free.minced.compat.DrawMode;
import free.minced.compat.Compat;
import free.minced.compat.Vertex;
import free.minced.events.Event;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.render.RenderSystemCompat;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.helpers.IEntityLiving;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormats;
import free.minced.compat.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Keeps the last few positions of every other living entity (recorded each tick by the LivingEntity mixin in
 * free.minced.mixin.combat), so hits and AttackAura can use where an entity just was.
 */
@ModuleDescriptor(name = "BackTrack", category = ModuleCategory.COMBAT)
public class BackTrack extends Module {
    public final BooleanSetting draw = new BooleanSetting("Draw", this, false);
    public final NumberSetting maxValue = new NumberSetting("Max Value", this, 5, 1, 10, 1);

    private static BackTrack instance;

    public BackTrack() {
        instance = this;
    }

    /** Is BackTrack on? (Cheap enough for the per-entity tick hook.) */
    public static boolean active() {
        return instance != null && instance.isEnabled();
    }

    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent) {
            for (Entity player1 : mc.world.getEntities()) {
                if (player1 instanceof IEntityLiving player) {
                    if (player == mc.player) continue;
                    while (player.getBackTrack().size() > maxValue.getValue().intValue()) {
                        player.getBackTrack().remove(0);
                    }
                }
            }
        }
        if (e instanceof Render3DEvent event) {
            if (!draw.isEnabled()) return;
            // a translucent box at every remembered position of moving entities (relative to the camera)
            Vec3d cameraPos = Compat.cameraPos();
            MatrixStack stack = event.getStack();
            BufferBuilder buffer = null;
            for (Entity entity : mc.world.getEntities()) {
                if (!(entity instanceof IEntityLiving) || entity == mc.player) continue;
                if (Math.hypot(entity.getVelocity().x, entity.getVelocity().z) <= 0) continue;
                float width = entity.getWidth() / 2.0F;
                float height = entity.getHeight();
                for (Position position : ((IEntityLiving) entity).getBackTrack()) {
                    if (buffer == null) {
                        stack.push();
                        RenderSystemCompat.disableCull();
                        buffer = Vertex.begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);
                    }
                    Vec3d pos = position.getPos();
                    addBox(buffer, stack.peek().getPositionMatrix(), (float) (pos.x - cameraPos.x), (float) (pos.y - cameraPos.y), (float) (pos.z - cameraPos.z), width, height);
                }
            }
            if (buffer != null) {
                Vertex.draw();
                RenderSystemCompat.enableCull();
                stack.pop();
            }
        }
    }

    /** The six faces of an entity-sized box standing at x, y, z. */
    private static void addBox(BufferBuilder b, Matrix4f m, float x, float y, float z, float width, float height) {
        int r = 255, g = 255, bl = 255, a = 100;
        // bottom
        Vertex.add(b, m, x - width, y, z - width, r, g, bl, a);
        Vertex.add(b, m, x + width, y, z - width, r, g, bl, a);
        Vertex.add(b, m, x + width, y, z + width, r, g, bl, a);
        Vertex.add(b, m, x - width, y, z + width, r, g, bl, a);
        // top
        Vertex.add(b, m, x - width, y + height, z - width, r, g, bl, a);
        Vertex.add(b, m, x + width, y + height, z - width, r, g, bl, a);
        Vertex.add(b, m, x + width, y + height, z + width, r, g, bl, a);
        Vertex.add(b, m, x - width, y + height, z + width, r, g, bl, a);
        // front
        Vertex.add(b, m, x - width, y, z - width, r, g, bl, a);
        Vertex.add(b, m, x + width, y, z - width, r, g, bl, a);
        Vertex.add(b, m, x + width, y + height, z - width, r, g, bl, a);
        Vertex.add(b, m, x - width, y + height, z - width, r, g, bl, a);
        // back
        Vertex.add(b, m, x - width, y, z + width, r, g, bl, a);
        Vertex.add(b, m, x + width, y, z + width, r, g, bl, a);
        Vertex.add(b, m, x + width, y + height, z + width, r, g, bl, a);
        Vertex.add(b, m, x - width, y + height, z + width, r, g, bl, a);
        // left
        Vertex.add(b, m, x - width, y, z - width, r, g, bl, a);
        Vertex.add(b, m, x - width, y, z + width, r, g, bl, a);
        Vertex.add(b, m, x - width, y + height, z + width, r, g, bl, a);
        Vertex.add(b, m, x - width, y + height, z - width, r, g, bl, a);
        // right
        Vertex.add(b, m, x + width, y, z - width, r, g, bl, a);
        Vertex.add(b, m, x + width, y, z + width, r, g, bl, a);
        Vertex.add(b, m, x + width, y + height, z + width, r, g, bl, a);
        Vertex.add(b, m, x + width, y + height, z - width, r, g, bl, a);
    }

    public static class Position {
        private final Vec3d pos;
        private final long time;

        public Vec3d getPos() {
            return this.pos;
        }

        public long getTime() {
            return this.time;
        }

        public Position(Vec3d pos, long time) {
            this.pos = pos;
            this.time = time;
        }
    }
}
