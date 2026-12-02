package free.minced.framework.screens;

import free.minced.framework.render.GuiHandler;
import free.minced.primary.IHolder;

public class MenuScreen extends GuiHandler implements IHolder {
    public float x;
    public float y;
    public float width;
    public float height;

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
}
