package free.minced.framework.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;

public final class MatrixCompat {

    public static Matrix4f getMatrix4f(Object obj) {
        if (obj instanceof PoseStack ms) {
            return ms.last().pose();
        } else if (obj instanceof Matrix3x2fStack st) {
            Matrix4f m = new Matrix4f();
            m.m00(st.m00());
            m.m01(st.m01());
            m.m02(0.0f);
            m.m03(0.0f);
            m.m10(st.m10());
            m.m11(st.m11());
            m.m12(0.0f);
            m.m13(0.0f);
            m.m20(0.0f);
            m.m21(0.0f);
            m.m22(1.0f);
            m.m23(0.0f);
            m.m30(st.m20());
            m.m31(st.m21());
            m.m32(0.0f);
            m.m33(1.0f);
            return m;
        }
        RenderSystem.getModelViewMatrix();
        return new Matrix4f();
    }

    public static void push(Object obj) {
        if (obj instanceof PoseStack ms) {
            ms.pushPose();
        } else if (obj instanceof Matrix3x2fStack st) {
            st.pushMatrix();
        }
    }

    public static void pop(Object obj) {
        if (obj instanceof PoseStack ms) {
            ms.popPose();
        } else if (obj instanceof Matrix3x2fStack st) {
            st.popMatrix();
        }
    }

    private MatrixCompat() {}
}
