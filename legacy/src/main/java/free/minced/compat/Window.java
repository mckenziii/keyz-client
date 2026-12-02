package free.minced.compat;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.Display;

/**
 * Modern Minecraft's window object on old Minecraft: the window size in pixels comes from the client, the GUI scale
 * from the game's scaled resolution (free.minced.compat.Window there), worked out the same way.
 */
public final class Window {
    private static final Window INSTANCE = new Window();

    private Window() {
    }

    public static Window get() {
        return INSTANCE;
    }

    private static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }

    public long getHandle() {
        return 0L;
    }

    public int getWidth() {
        return mc().width;
    }

    public int getHeight() {
        return mc().height;
    }

    public int getFramebufferWidth() {
        return mc().width;
    }

    public int getFramebufferHeight() {
        return mc().height;
    }

    public double getScaleFactor() {
        return this.calculateScaleFactor(mc().options.guiScale, mc().forcesUnicodeFont());
    }

    /** The GUI scale for a scale setting (0 = auto), like vanilla's scaled resolution. */
    public int calculateScaleFactor(int guiScale, boolean forceUnicodeFont) {
        int scale = 1;
        int max = guiScale == 0 ? 1000 : guiScale;
        while (scale < max && this.getWidth() / (scale + 1) >= 320 && this.getHeight() / (scale + 1) >= 240) {
            scale++;
        }
        if (forceUnicodeFont && scale % 2 != 0 && scale != 1) {
            scale--;
        }
        return scale;
    }

    public int getScaledWidth() {
        return (int) Math.ceil(this.getWidth() / this.getScaleFactor());
    }

    public int getScaledHeight() {
        return (int) Math.ceil(this.getHeight() / this.getScaleFactor());
    }

    public boolean isFullscreen() {
        return Display.isFullscreen();
    }
}
