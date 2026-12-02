package free.minced.framework.interfaces.api;

import free.minced.compat.DrawContext;
import free.minced.primary.IHolder;
import free.minced.framework.render.GuiHandler;

@SuppressWarnings("all")
public class CustomElement extends GuiHandler implements IHolder {
    public float x;
    public float y;
    public float width;
    public float height;
    private boolean isDisplayingElement;

    public void init() {
    }

    public void render(DrawContext pDrawContextint, int mouseX, int mouseY) {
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

    public boolean isDisplayingElement() {
        return this.isDisplayingElement;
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

    public void setDisplayingElement(boolean isDisplayingElement) {
        this.isDisplayingElement = isDisplayingElement;
    }
}
