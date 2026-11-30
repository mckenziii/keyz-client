package free.minced.framework.render2;

public class ColorUtil {
    private static final int[] TEXTURE_COLORS_4 = new int[4];
    private static final int[] FRAMEBUFFER_COLORS_4 = new int[4];
    
    public static int[] solid(int color) {
        return new int[]{color, color, color, color};
    }
    public static int[] solid8(int color) {
        return new int[]{color, color, color, color, color, color, color, color};
    }
    
    public static int[] textureColors(int color) {
        for (int i = 0; i < TEXTURE_COLORS_4.length; i++) {
            TEXTURE_COLORS_4[i] = color;
        }
        return TEXTURE_COLORS_4;
    }
    
    public static int[] framebufferColors(int color) {
        for (int i = 0; i < FRAMEBUFFER_COLORS_4.length; i++) {
            FRAMEBUFFER_COLORS_4[i] = color;
        }
        return FRAMEBUFFER_COLORS_4;
    }
    
    public static int multRed(int color, float multiplier) {
        int r = Math.min(255, (int)((color >> 16 & 0xFF) * multiplier));
        return (color & 0xFF00FFFF) | (r << 16);
    }
    public static int multAlpha(int color, float multiplier) {
        int a = Math.min(255, (int)((color >> 24 & 0xFF) * multiplier));
        return (color & 0x00FFFFFF) | (a << 24);
    }
    public static int lerpColor(int c1, int c2, float t) {
        int a = (int)((c1 >> 24 & 0xFF) + ((c2 >> 24 & 0xFF) - (c1 >> 24 & 0xFF)) * t);
        int r = (int)((c1 >> 16 & 0xFF) + ((c2 >> 16 & 0xFF) - (c1 >> 16 & 0xFF)) * t);
        int g = (int)((c1 >> 8 & 0xFF) + ((c2 >> 8 & 0xFF) - (c1 >> 8 & 0xFF)) * t);
        int b = (int)((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return a << 24 | r << 16 | g << 8 | b;
    }
    public static int rgba(int r, int g, int b, int a) {
        return a << 24 | r << 16 | g << 8 | b;
    }
    public static int interpolateColor(int c1, int c2, float t) {
        return lerpColor(c1, c2, t);
    }
}
