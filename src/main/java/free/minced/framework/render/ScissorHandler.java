package free.minced.framework.render;

import free.minced.primary.AdjustedDisplay;
import free.minced.primary.IHolder;
import org.lwjgl.opengl.GL11;

public class ScissorHandler implements IHolder {
    public static void doScissor(double x, double y, double width, double height) {
        final double scale = AdjustedDisplay.getScaleFactor().doubleValue();

        y = sr.getScaledHeight().floatValue() - y;

        x *= scale;
        y *= scale;
        width *= scale;
        height *= scale;

        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) x, (int) (y - height), (int) width, (int) height);
    }
    public static void end() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
