package free.minced.framework.render.shaders;

import free.minced.framework.render.shaders.impl.BlurShader;
import free.minced.framework.render.shaders.impl.RoundedShader;
import free.minced.framework.render2.Render2D;
import java.awt.*;

public class ShaderHandler {
    public static RoundedShader ROUNDED_SHADER;
    public static BlurShader BLUR_SHADER;

    public static void initShaders() {
        System.out.println("initializating shaders");
        ROUNDED_SHADER = new RoundedShader();
        BLUR_SHADER = new BlurShader();
    }

    public static void drawColoredRect(Object matrices, float x, float y, float width, float height, Color color) {
        Render2D.rect(x, y, width, height, color.getRGB());
    }

    public static void drawRoundGradient(Object matrices, float x, float y, float width, float height, float radius, Color c1, Color c2) {
        Render2D.gradientRect(x, y, width, height, new int[]{c1.getRGB(), c2.getRGB(), c2.getRGB(), c1.getRGB()}, radius);
    }

    public static void drawRoundedBlur(Object matrices, float x, float y, float width, float height, float radius, Color c1, float blurStrenth, float blurOpacity) {
        Render2D.rect(x, y, width, height, c1.getRGB(), radius);
    }

    /**
     * Callers pass corners as top-left, bottom-left, top-right, bottom-right (the original renderer's order, e.g.
     * HUD style "Left" = first, second, transparent, transparent). Render2D wants TL, TR, BR, BL.
     */
    public static void drawRoundGradient(Object matrices, float x, float y, float width, float height, float radius, Color c1, Color c2, Color c3, Color c4) {
        Render2D.gradientRect(x, y, width, height, new int[]{c1.getRGB(), c3.getRGB(), c4.getRGB(), c2.getRGB()}, radius);
    }

    public static void drawRound(Object matrices, float x, float y, float width, float height, float radius, Color c1) {
        Render2D.rect(x, y, width, height, c1.getRGB(), radius);
    }
}
