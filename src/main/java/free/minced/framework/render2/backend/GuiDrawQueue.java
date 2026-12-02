package free.minced.framework.render2.backend;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.BufferUtils;

/**
 * KeYZ's own GUI draws (the render2 shader quads and the scissor box), held back while Minecraft 26.1+ builds its
 * GUI and drawn when it actually draws the GUI.
 * <p>
 * From 26.1 a frame is extracted first (Gui/Screen "extractRenderState", which is where KeYZ's HUD and screens run)
 * and rendered afterwards; the render step clears the screen and draws the world, so anything KeYZ drew straight
 * away during extraction would be wiped. While {@link #recording()} the draws are queued, and {@link #flush()} runs
 * them right before Minecraft draws its own GUI: on top of the world and under vanilla GUI elements, the same place
 * they land on 1.21.6-1.21.11 (where GuiGraphics was already deferred but the world was drawn first).
 * On older versions nothing records, so every draw runs immediately.
 */
public final class GuiDrawQueue {
    private static final List<Runnable> QUEUE = new ArrayList<>();
    private static boolean recording;
    /** Per-frame copies of the queued draws' data (direct memory, reused every frame, freed by the GC when replaced). */
    private static ByteBuffer arena;
    private static int arenaUsed;

    private GuiDrawQueue() {
    }

    /** Minecraft starts building the GUI: draws from now on are queued (anything left from a frame never drawn is dropped). */
    public static void begin() {
        QUEUE.clear();
        arenaUsed = 0;
        recording = true;
    }

    /** Minecraft finished building the GUI. */
    public static void end() {
        recording = false;
    }

    public static boolean recording() {
        return recording;
    }

    /** A copy of {@code data}'s remaining bytes that stays valid until the queue is drawn (for queued draws). */
    public static ByteBuffer copy(ByteBuffer data) {
        int size = data.remaining();
        if (arena == null || arena.capacity() - arenaUsed < size) {
            // the old arena stays alive as long as copies already handed out reference it
            arena = BufferUtils.createByteBuffer(Math.max(size, arena == null ? 1 << 16 : arena.capacity() * 2));
            arenaUsed = 0;
        }
        ByteBuffer copy = arena.slice(arenaUsed, size).order(data.order());
        copy.put(0, data, data.position(), size);
        arenaUsed += size;
        return copy;
    }

    /** Runs {@code draw} now, or queues it while the GUI is being built. */
    public static void submit(Runnable draw) {
        if (recording) {
            QUEUE.add(draw);
        } else {
            draw.run();
        }
    }

    /** Draws everything queued, in order. */
    public static void flush() {
        if (QUEUE.isEmpty()) {
            return;
        }
        List<Runnable> draws = new ArrayList<>(QUEUE);
        QUEUE.clear();
        boolean wasRecording = recording;
        recording = false;
        try {
            for (Runnable draw : draws) {
                draw.run();
            }
        } finally {
            recording = wasRecording;
        }
    }
}
