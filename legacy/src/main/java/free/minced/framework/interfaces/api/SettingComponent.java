package free.minced.framework.interfaces.api;

import free.minced.compat.DrawContext;
import free.minced.framework.interfaces.impl.module.ModuleComponent;
import free.minced.primary.IHolder;
import free.minced.framework.animation.normal.Animation;
import free.minced.framework.animation.normal.Easing;
import free.minced.framework.render.GuiHandler;
import free.minced.systems.setting.Setting;

@SuppressWarnings("unused")
public class SettingComponent extends GuiHandler implements IHolder {
    public float x;
    public float y;
    public float width;
    public float height = 20;
    public boolean hoveringClickableArea; // условие при котором сеттинг будет нажиматся, если условие не будет соблюдено, при нажатии ничего не произойдет
    protected Setting setting;
    private Animation animation = new Animation(Easing.EASE_IN_CIRC, 350);
    private final ModuleComponent moduleComponent;

    public SettingComponent(Setting setting, ModuleComponent moduleComponent) {
        this.setting = setting;
        this.moduleComponent = moduleComponent;
    }

    public void init() {
    }

    public void render(DrawContext pDrawContext, float x, float y, int mouseX, int mouseY) {
        this.x = x;
        this.y = y;
    }

    public void mouseClicked(double mouseX, double mouseY, int button) {
    }

    public void mouseReleased(double mouseX, double mouseY, int button) {
    }

    public void keyPressed(int keyCode, int scanCode, int modifiers) {
    }

    public void charTyped(char codePoint, int modifiers) {
    }

    public float getX() {
        return this.x;
    }

    public float getY() {
        return this.y;
    }

    public float getWidth() {
        return this.width;
    }

    public float getHeight() {
        return this.height;
    }

    public boolean isHoveringClickableArea() {
        return this.hoveringClickableArea;
    }

    public Setting getSetting() {
        return this.setting;
    }

    public Animation getAnimation() {
        return this.animation;
    }

    public ModuleComponent getModuleComponent() {
        return this.moduleComponent;
    }

    public void setX(float x) {
        this.x = x;
    }

    public void setY(float y) {
        this.y = y;
    }

    public void setWidth(float width) {
        this.width = width;
    }

    public void setHeight(float height) {
        this.height = height;
    }

    public void setHoveringClickableArea(boolean hoveringClickableArea) {
        this.hoveringClickableArea = hoveringClickableArea;
    }

    public void setSetting(Setting setting) {
        this.setting = setting;
    }

    public void setAnimation(Animation animation) {
        this.animation = animation;
    }
}
