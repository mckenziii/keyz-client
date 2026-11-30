package free.minced.framework.render;

import org.joml.Matrix3x2fStack;

public class GLHandler {
    public static void scaleStart(Matrix3x2fStack poseStack, float x, float y, float scale) {
        poseStack.pushMatrix();
        poseStack.translate(x, y);
        poseStack.scale(scale, scale);
        poseStack.translate(- x, - y);
    }

    public static void scaleEnd(Matrix3x2fStack poseStack) {
        poseStack.popMatrix();
    }
}
