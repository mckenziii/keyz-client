package free.minced.compat;

import net.minecraft.client.gui.GuiGraphics;
//? if >=1.21.6 {
import org.joml.Matrix3x2fStack;
//?} else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
*///?}

/**
 * The GUI transform stack KeYZ draws with. From 1.21.6 GuiGraphics.pose() is a 2D Matrix3x2fStack; before, a 3D
 * PoseStack. KeYZ code takes and passes this instead, with the 2D method names, so it reads the same on every version.
 */
public final class GuiMatrix {
    //? if >=1.21.6 {
    private final Matrix3x2fStack stack;

    private GuiMatrix(Matrix3x2fStack stack) {
        this.stack = stack;
    }
    //?} else {
    /*private final PoseStack stack;

    private GuiMatrix(PoseStack stack) {
        this.stack = stack;
    }
    *///?}

    /** The GUI transform stack of a draw context. */
    public static GuiMatrix of(GuiGraphics graphics) {
        return new GuiMatrix(graphics.pose());
    }

    public GuiMatrix pushMatrix() {
        //? if >=1.21.6 {
        this.stack.pushMatrix();
        //?} else
        /*this.stack.pushPose();*/
        return this;
    }

    public GuiMatrix popMatrix() {
        //? if >=1.21.6 {
        this.stack.popMatrix();
        //?} else
        /*this.stack.popPose();*/
        return this;
    }

    public GuiMatrix translate(float x, float y) {
        //? if >=1.21.6 {
        this.stack.translate(x, y);
        //?} else
        /*this.stack.translate(x, y, 0.0F);*/
        return this;
    }

    public GuiMatrix scale(float x, float y) {
        //? if >=1.21.6 {
        this.stack.scale(x, y);
        //?} else
        /*this.stack.scale(x, y, 1.0F);*/
        return this;
    }

    /** Turns by {@code radians} around the screen's z axis. */
    public GuiMatrix rotate(float radians) {
        //? if >=1.21.6 {
        this.stack.rotate(radians);
        //?} else
        /*this.stack.mulPose(Axis.ZP.rotation(radians));*/
        return this;
    }

    // The current transform as a 2D affine matrix: x' = m00*x + m10*y + m20, y' = m01*x + m11*y + m21.

    //? if >=1.21.6 {
    public float m00() { return this.stack.m00(); }
    public float m01() { return this.stack.m01(); }
    public float m10() { return this.stack.m10(); }
    public float m11() { return this.stack.m11(); }
    public float m20() { return this.stack.m20(); }
    public float m21() { return this.stack.m21(); }
    //?} else {
    /*private Matrix4f top() { return this.stack.last().pose(); }
    public float m00() { return this.top().m00(); }
    public float m01() { return this.top().m01(); }
    public float m10() { return this.top().m10(); }
    public float m11() { return this.top().m11(); }
    public float m20() { return this.top().m30(); }
    public float m21() { return this.top().m31(); }
    *///?}
}
