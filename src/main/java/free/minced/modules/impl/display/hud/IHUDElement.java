package free.minced.modules.impl.display.hud;

import free.minced.compat.GuiMatrix;
import free.minced.framework.animation.normal.Animation;
import free.minced.framework.color.CustomColor;
import free.minced.systems.draggable.Draggable;

public interface IHUDElement {

    void render(GuiMatrix matrixStack);

    float getDefaultWidth();

    float getHeaderHeight();

    float getCornerRadius();

    Animation getPotionsAnimation();

    Animation getWidthAnimation();

    Animation getHeightAnimation();


    String getHeaderLabel();

    boolean isDraggable();

    Draggable getDraggable();

    boolean isVisible();

    CustomColor getHeaderColor();

    CustomColor getBackgroundColor();

}
