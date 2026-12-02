package free.minced.compat;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.lwjgl.BufferUtils;

/** LWJGL 3's off-heap buffer helpers on LWJGL 2: direct buffers in native order, freed by the garbage collector. */
public final class MemoryUtil {
    private MemoryUtil() {
    }

    public static ByteBuffer memAlloc(int size) {
        return BufferUtils.createByteBuffer(size);
    }

    public static FloatBuffer memAllocFloat(int size) {
        return BufferUtils.createFloatBuffer(size);
    }

    public static IntBuffer memAllocInt(int size) {
        return BufferUtils.createIntBuffer(size);
    }

    public static ByteBuffer memRealloc(ByteBuffer buffer, int size) {
        ByteBuffer bigger = BufferUtils.createByteBuffer(size);
        buffer.flip();
        bigger.put(buffer);
        return bigger;
    }

    public static void memFree(java.nio.Buffer buffer) {
    }
}
