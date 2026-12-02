package free.minced.compat;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.joml.Vector4fc;

/**
 * Game calls that differ between Minecraft versions, kept in one place so the rest of KeYZ calls these helpers and
 * reads the same on every version. The //? blocks are switched by Stonecutter for the version being built (see
 * stonecutter.gradle.kts); the code in git is the 1.21.11 form.
 */
public final class Compat {
    private Compat() {
    }

    // ---------------------------------------------------------------- camera

    public static float pitch(Camera camera) {
        //? if >=1.21.11 {
        return camera.xRot();
        //?} else
        /*return camera.getXRot();*/
    }

    public static float yaw(Camera camera) {
        //? if >=1.21.11 {
        return camera.yRot();
        //?} else
        /*return camera.getYRot();*/
    }

    public static BlockPos blockPos(Camera camera) {
        //? if >=1.21.11 {
        return camera.blockPosition();
        //?} else
        /*return camera.getBlockPosition();*/
    }

    // ---------------------------------------------------------------- rendering

    /** Per-vertex line width (1.21.11+); before that lines use the pipeline's width, so this does nothing. */
    public static VertexConsumer lineWidth(VertexConsumer vertex, float width) {
        //? if >=1.21.11 {
        return vertex.setLineWidth(width);
        //?} else
        /*return vertex;*/
    }

    /** A GPU buffer (the size is a long from 1.21.11, an int before). */
    public static GpuBuffer createBuffer(Supplier<String> label, int usage, long size) {
        //? if >=1.21.11 {
        return RenderSystem.getDevice().createBuffer(label, usage, size);
        //?} else
        /*return RenderSystem.getDevice().createBuffer(label, usage, (int) size);*/
    }

    /** The per-draw transform uniforms (before 1.21.11 they also carried a line width). */
    public static GpuBufferSlice writeTransform(Matrix4fc modelView, Vector4fc colorModulator, Vector3fc modelOffset, Matrix4fc textureMatrix) {
        //? if >=1.21.11 {
        return RenderSystem.getDynamicUniforms().writeTransform(modelView, colorModulator, modelOffset, textureMatrix);
        //?} else
        /*return RenderSystem.getDynamicUniforms().writeTransform(modelView, colorModulator, modelOffset, textureMatrix, 1.0F);*/
    }

    // ---------------------------------------------------------------- registries

    /** A registry key's id as text, e.g. "minecraft:sharpness". */
    public static String keyId(ResourceKey<?> key) {
        //? if >=1.21.11 {
        return key.identifier().toString();
        //?} else
        /*return key.location().toString();*/
    }
}
