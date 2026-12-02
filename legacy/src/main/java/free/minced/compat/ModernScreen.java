package free.minced.compat;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * A screen with modern Minecraft's callbacks (draw context, double mouse positions, GLFW key codes, scrolling,
 * character typing and key releases), driven by old Minecraft's screen callbacks. KeYZ's screens extend this.
 */
public abstract class ModernScreen extends Screen {
    protected final Text title;
    private int lastDragX;
    private int lastDragY;

    protected ModernScreen(Text title) {
        this.title = title;
    }

    public Text getTitle() {
        return this.title;
    }

    // ---- modern callbacks, overridden by KeYZ's screens ----

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && this.shouldCloseOnEsc()) {
            this.close();
            return true;
        }
        return false;
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return false;
    }

    public boolean charTyped(char chr, int modifiers) {
        return false;
    }

    public boolean shouldPause() {
        return false;
    }

    public boolean shouldCloseOnEsc() {
        return true;
    }

    public void close() {
        this.client.setScreen(null);
    }

    public void renderBackground(DrawContext context) {
        this.renderBackground();
    }

    // ---- old Minecraft's callbacks, passed on ----

    @Override
    public final void render(int mouseX, int mouseY, float tickDelta) {
        this.render(new DrawContext(this.client), mouseX, mouseY, tickDelta);
    }

    @Override
    protected final void mouseClicked(int mouseX, int mouseY, int button) {
        this.lastDragX = mouseX;
        this.lastDragY = mouseY;
        this.mouseClicked((double) mouseX, (double) mouseY, button);
    }

    @Override
    protected final void mouseReleased(int mouseX, int mouseY, int button) {
        this.mouseReleased((double) mouseX, (double) mouseY, button);
    }

    @Override
    protected final void mouseDragged(int mouseX, int mouseY, int button, long sinceClick) {
        this.mouseDragged((double) mouseX, (double) mouseY, button, mouseX - this.lastDragX, mouseY - this.lastDragY);
        this.lastDragX = mouseX;
        this.lastDragY = mouseY;
    }

    @Override
    public void handleMouse() {
        super.handleMouse();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            double x = Mouse.getEventX() * this.width / (double) this.client.width;
            double y = this.height - Mouse.getEventY() * this.height / (double) this.client.height - 1;
            this.mouseScrolled(x, y, wheel > 0 ? 1.0 : -1.0);
        }
    }

    @Override
    public void handleKeyboard() {
        char chr = Keyboard.getEventCharacter();
        int code = Keyboard.getEventKey();
        int mods = GLFW.modifiers();
        if (Keyboard.getEventKeyState()) {
            if (code != Keyboard.KEY_NONE) {
                this.keyPressed(GLFW.fromLwjgl(code), code, mods);
            }
            if (chr >= ' ' && chr != 127) {
                this.charTyped(chr, mods);
            }
        } else if (code != Keyboard.KEY_NONE) {
            this.keyReleased(GLFW.fromLwjgl(code), code, mods);
        }
        this.client.handleKeyInput();
    }

    @Override
    protected final void keyPressed(char chr, int code) {
    }

    @Override
    public boolean shouldPauseGame() {
        return this.shouldPause();
    }
}
