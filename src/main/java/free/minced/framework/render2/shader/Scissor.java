package free.minced.framework.render2.shader;

import java.util.ArrayDeque;
import java.util.Deque;
import free.minced.framework.render2.backend.GuiDrawQueue;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

public class Scissor {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Deque<int[]> scissorStack = new ArrayDeque<>();

    public static void enable(float x, float y, float width, float height) {
        int currentGuiScale = mc.getWindow().calculateScale(
            (Integer) mc.options.guiScale().get(), mc.isEnforceUnicode());
        int windowHeight = mc.getWindow().getScreenHeight();
        int scissorX = (int) (x * currentGuiScale);
        int scissorY = (int) ((float) windowHeight - (y + height) * currentGuiScale);
        int scissorWidth = (int) (width * currentGuiScale);
        int scissorHeight = (int) (height * currentGuiScale);
        scissorX = Math.max(0, scissorX);
        scissorY = Math.max(0, scissorY);
        scissorWidth = Math.max(0, scissorWidth);
        scissorHeight = Math.max(0, scissorHeight);
        if (!scissorStack.isEmpty()) {
            int[] parent = scissorStack.peek();
            int parentX = parent[0], parentY = parent[1];
            int parentX2 = parentX + parent[2], parentY2 = parentY + parent[3];
            int newX2 = scissorX + scissorWidth, newY2 = scissorY + scissorHeight;
            scissorX = Math.max(scissorX, parentX);
            scissorY = Math.max(scissorY, parentY);
            newX2 = Math.min(newX2, parentX2);
            newY2 = Math.min(newY2, parentY2);
            scissorWidth = Math.max(0, newX2 - scissorX);
            scissorHeight = Math.max(0, newY2 - scissorY);
        }
        scissorStack.push(new int[]{scissorX, scissorY, scissorWidth, scissorHeight});
        apply(scissorX, scissorY, scissorWidth, scissorHeight);
    }

    public static void disable() {
        if (!scissorStack.isEmpty()) scissorStack.pop();
        if (scissorStack.isEmpty()) {
            GuiDrawQueue.submit(() -> GL11.glDisable(3089));
        } else {
            int[] parent = scissorStack.peek();
            apply(parent[0], parent[1], parent[2], parent[3]);
        }
    }

    public static void reset() {
        scissorStack.clear();
        GuiDrawQueue.submit(() -> GL11.glDisable(3089));
    }

    /** The GL scissor box, set when KeYZ's queued GUI draws run (see GuiDrawQueue), or now on older versions. */
    private static void apply(int x, int y, int width, int height) {
        GuiDrawQueue.submit(() -> {
            GL11.glEnable(3089);
            GL11.glScissor(x, y, width, height);
        });
    }
}
