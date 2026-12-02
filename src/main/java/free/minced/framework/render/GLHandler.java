package free.minced.framework.render;

import free.minced.compat.GuiMatrix;

public class GLHandler {
    public static void scaleStart(GuiMatrix poseStack, float x, float y, float scale) {
        poseStack.pushMatrix();
        poseStack.translate(x, y);
        poseStack.scale(scale, scale);
        poseStack.translate(- x, - y);
    }

    public static void scaleEnd(GuiMatrix poseStack) {
        poseStack.popMatrix();
    }
}
