package free.minced.framework.render;

import free.minced.compat.GuiMatrix;
import free.minced.compat.MatrixStack;
import org.joml.Matrix4f;

public final class MatrixCompat {

    /** The transform of a GUI (GuiMatrix) or world (PoseStack) matrix stack as a 4x4 matrix. */
    public static Matrix4f getMatrix4f(Object obj) {
        if (obj instanceof MatrixStack ms) {
            return ms.peek().getPositionMatrix();
        } else if (obj instanceof GuiMatrix st) {
            Matrix4f m = new Matrix4f();
            m.m00(st.m00());
            m.m01(st.m01());
            m.m10(st.m10());
            m.m11(st.m11());
            m.m30(st.m20());
            m.m31(st.m21());
            return m;
        }
        return new Matrix4f();
    }

    private MatrixCompat() {}
}
