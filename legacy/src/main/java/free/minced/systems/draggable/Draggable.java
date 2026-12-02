package free.minced.systems.draggable;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import net.minecraft.client.gui.screen.ChatScreen;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import static free.minced.primary.IHolder.mc;

/**
 * @author jbk
 * Draggable handler
 */
public class Draggable {
    // current draggable x position
    @Expose
    @SerializedName("x")
    private float x;
    // current draggable y position
    @Expose
    @SerializedName("y")
    private float y;
    // default draggable x, y position
    public float initX;
    public float initY;
    // position of draggable when dragging is started
    private float startX;
    private float startY;
    private boolean dragging;
    private int draggingValues;
    // dimensions of the draggable
    private float width;
    private float height;
    // name of the draggable
    @Expose
    @SerializedName("name")
    private final String name;
    // parent of the draggable
    private final Module parent;
    private static Draggable currentDraggable = null;

    /**
     * constructor
     *
     * @param parent module parent of the draggable
     * @param name   name of the draggable
     * @param initX  default x position of the draggable
     * @param initY  default y position of the draggable
     * @param width  width of the draggable
     * @param height height of the draggable
     */
    public Draggable(Module parent, String name, float initX, float initY, float width, float height) {
        this.parent = parent;
        this.name = name;
        // position
        this.x = initX;
        this.y = initY;
        this.initX = initX;
        this.initY = initY;
        // dimensions
        this.width = width;
        this.height = height;
    }

    /**
     * constructor
     *
     * @param parent module parent of the draggable
     * @param name   name of the draggable
     * @param initX  default x position of the draggable
     * @param initY  default y position of the draggable
     */
    public Draggable(Module parent, String name, float initX, float initY) {
        this.parent = parent;
        this.name = name;
        // position
        this.x = initX;
        this.y = initY;
        this.initX = initX;
        this.initY = initY;
    }

    public static float scrollAnimate(float endPoint, float current, float speed) {
        return current + (endPoint - current) * speed;
    }

    public final void onRender(int mouseX, int mouseY) {
        if (!(mc.currentScreen instanceof ChatScreen)) {
            dragging = false;
            return;
        }
        if (dragging) {
            this.x = scrollAnimate((normaliseX() - startX), getX(), 0.15F);
            this.y = scrollAnimate((normaliseY() - startY), getY(), 0.15F);
        }
    }

    public final void onClick() {
        if (isHovering() && currentDraggable == null) {
            dragging = true;
            startX = (int) (normaliseX() - x);
            startY = (int) (normaliseY() - y);
            currentDraggable = this;
        }
    }

    public boolean isHovering() {
        return normaliseX() > Math.min(x, x + width) && normaliseX() < Math.max(x, x + width) && normaliseY() > Math.min(y, y + height) && normaliseY() < Math.max(y, y + height);
    }

    public int normaliseX() {
        return (int) (org.lwjgl.input.Mouse.getX() / DrawHandler.getScaleFactor());
    }

    public int normaliseY() {
        return (int) ((mc.height - org.lwjgl.input.Mouse.getY() - 1) / DrawHandler.getScaleFactor());
    }

    // handle mouse release
    public final void onRelease(int button) {
        dragging = false;
        currentDraggable = null;
    }

    public float getX() {
        return this.x;
    }

    public float getY() {
        return this.y;
    }

    public float getInitX() {
        return this.initX;
    }

    public float getInitY() {
        return this.initY;
    }

    public float getStartX() {
        return this.startX;
    }

    public float getStartY() {
        return this.startY;
    }

    public boolean isDragging() {
        return this.dragging;
    }

    public int getDraggingValues() {
        return this.draggingValues;
    }

    public float getWidth() {
        return this.width;
    }

    public float getHeight() {
        return this.height;
    }

    public String getName() {
        return this.name;
    }

    public Module getParent() {
        return this.parent;
    }

    public void setX(float x) {
        this.x = x;
    }

    public void setY(float y) {
        this.y = y;
    }

    public void setInitX(float initX) {
        this.initX = initX;
    }

    public void setInitY(float initY) {
        this.initY = initY;
    }

    public void setStartX(float startX) {
        this.startX = startX;
    }

    public void setStartY(float startY) {
        this.startY = startY;
    }

    public void setDragging(boolean dragging) {
        this.dragging = dragging;
    }

    public void setDraggingValues(int draggingValues) {
        this.draggingValues = draggingValues;
    }

    public void setWidth(float width) {
        this.width = width;
    }

    public void setHeight(float height) {
        this.height = height;
    }

    @Override
    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof Draggable)) return false;
        Draggable other = (Draggable) o;
        if (!other.canEqual((Object) this)) return false;
        if (Float.compare(this.getX(), other.getX()) != 0) return false;
        if (Float.compare(this.getY(), other.getY()) != 0) return false;
        if (Float.compare(this.getInitX(), other.getInitX()) != 0) return false;
        if (Float.compare(this.getInitY(), other.getInitY()) != 0) return false;
        if (Float.compare(this.getStartX(), other.getStartX()) != 0) return false;
        if (Float.compare(this.getStartY(), other.getStartY()) != 0) return false;
        if (this.isDragging() != other.isDragging()) return false;
        if (this.getDraggingValues() != other.getDraggingValues()) return false;
        if (Float.compare(this.getWidth(), other.getWidth()) != 0) return false;
        if (Float.compare(this.getHeight(), other.getHeight()) != 0) return false;
        Object this$name = this.getName();
        Object other$name = other.getName();
        if (this$name == null ? other$name != null : !this$name.equals(other$name)) return false;
        Object this$parent = this.getParent();
        Object other$parent = other.getParent();
        if (this$parent == null ? other$parent != null : !this$parent.equals(other$parent)) return false;
        return true;
    }

    protected boolean canEqual(Object other) {
        return other instanceof Draggable;
    }

    @Override
    public int hashCode() {
        int PRIME = 59;
        int result = 1;
        result = result * PRIME + Float.floatToIntBits(this.getX());
        result = result * PRIME + Float.floatToIntBits(this.getY());
        result = result * PRIME + Float.floatToIntBits(this.getInitX());
        result = result * PRIME + Float.floatToIntBits(this.getInitY());
        result = result * PRIME + Float.floatToIntBits(this.getStartX());
        result = result * PRIME + Float.floatToIntBits(this.getStartY());
        result = result * PRIME + (this.isDragging() ? 79 : 97);
        result = result * PRIME + this.getDraggingValues();
        result = result * PRIME + Float.floatToIntBits(this.getWidth());
        result = result * PRIME + Float.floatToIntBits(this.getHeight());
        Object $name = this.getName();
        result = result * PRIME + ($name == null ? 43 : $name.hashCode());
        Object $parent = this.getParent();
        result = result * PRIME + ($parent == null ? 43 : $parent.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "Draggable(x=" + this.getX() + ", y=" + this.getY() + ", initX=" + this.getInitX() + ", initY=" + this.getInitY() + ", startX=" + this.getStartX() + ", startY=" + this.getStartY() + ", dragging=" + this.isDragging() + ", draggingValues=" + this.getDraggingValues() + ", width=" + this.getWidth() + ", height=" + this.getHeight() + ", name=" + this.getName() + ", parent=" + this.getParent() + ")";
    }
}
