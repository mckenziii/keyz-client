package free.minced.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Key and mouse-button numbers. KeYZ uses GLFW's numbers everywhere (module binds, saved configs); up to 26.2 they are
 * Minecraft's own numbers too. 26.3 moved Minecraft to SDL3: its key codes are SDL scancodes and its mouse buttons
 * count from 1 (left, middle, right), so codes coming from Minecraft go through {@link #fromGame}/{@link #mouseFromGame}
 * and codes going to it through {@link #toGame}.
 */
public final class Keys {
    /** GLFW key code, SDL scancode pairs (from Minecraft's InputConstants of 1.21.11 and 26.3, matched by name). */
    private static final int[] GLFW_SDL = {
            32, 44, 39, 52, 44, 54, 45, 45, 46, 55, 47, 56, 48, 39, 49, 30, 50, 31, 51, 32, 52, 33, 53, 34, 54, 35,
            55, 36, 56, 37, 57, 38, 59, 51, 61, 46, 65, 4, 66, 5, 67, 6, 68, 7, 69, 8, 70, 9, 71, 10, 72, 11, 73, 12,
            74, 13, 75, 14, 76, 15, 77, 16, 78, 17, 79, 18, 80, 19, 81, 20, 82, 21, 83, 22, 84, 23, 85, 24, 86, 25,
            87, 26, 88, 27, 89, 28, 90, 29, 91, 47, 92, 49, 93, 48, 96, 53, 256, 41, 257, 40, 258, 43, 259, 42, 260, 73,
            261, 76, 262, 79, 263, 80, 264, 81, 265, 82, 266, 75, 267, 78, 268, 74, 269, 77, 280, 57, 281, 71, 282, 83,
            283, 70, 284, 72, 290, 58, 291, 59, 292, 60, 293, 61, 294, 62, 295, 63, 296, 64, 297, 65, 298, 66, 299, 67,
            300, 68, 301, 69, 302, 104, 303, 105, 304, 106, 305, 107, 306, 108, 307, 109, 308, 110, 309, 111, 310, 112,
            311, 113, 312, 114, 313, 115, 320, 98, 321, 89, 322, 90, 323, 91, 324, 92, 325, 93, 326, 94, 327, 95,
            328, 96, 329, 97, 330, 220, 332, 85, 334, 87, 335, 88, 336, 103, 340, 225, 341, 224, 342, 226, 343, 227,
            344, 229, 345, 228, 346, 230, 347, 231
    };
    private static final java.util.Map<Integer, Integer> TO_GAME = new java.util.HashMap<>();
    private static final java.util.Map<Integer, Integer> FROM_GAME = new java.util.HashMap<>();

    static {
        for (int i = 0; i < GLFW_SDL.length; i += 2) {
            TO_GAME.put(GLFW_SDL[i], GLFW_SDL[i + 1]);
            FROM_GAME.put(GLFW_SDL[i + 1], GLFW_SDL[i]);
        }
    }

    private Keys() {
    }

    /** Whether Minecraft's key codes are SDL scancodes (26.3+) rather than GLFW key codes. */
    private static boolean sdl() {
        //? if >=26.3 {
        /*return true;
        *///?} else
        return false;
    }

    /** A key code from Minecraft (a key event, a key mapping) as a GLFW key code. */
    public static int fromGame(int key) {
        if (!sdl() || key < 0) return key;
        return FROM_GAME.getOrDefault(key, GLFW.GLFW_KEY_UNKNOWN);
    }

    /** A GLFW key code as Minecraft's key code. */
    public static int toGame(int key) {
        if (!sdl() || key < 0) return key;
        return TO_GAME.getOrDefault(key, -1);
    }

    /** A mouse button from Minecraft as GLFW's number (0 left, 1 right, 2 middle, 3+ side buttons). */
    public static int mouseFromGame(int button) {
        if (!sdl()) return button;
        return switch (button) {
            case 1 -> 0;
            case 2 -> 2;
            case 3 -> 1;
            default -> button - 1;
        };
    }

    /** A GLFW mouse button as Minecraft's number. */
    public static int mouseToGame(int button) {
        if (!sdl()) return button;
        return switch (button) {
            case 0 -> 1;
            case 1 -> 3;
            case 2 -> 2;
            default -> button + 1;
        };
    }

    /** Modifier flags from Minecraft (SDL's from 26.3) as GLFW's (shift 1, control 2, alt 4, super 8). */
    public static int modsFromGame(int mods) {
        if (!sdl()) return mods;
        int glfw = 0;
        if ((mods & 0x0003) != 0) glfw |= GLFW.GLFW_MOD_SHIFT;
        if ((mods & 0x00C0) != 0) glfw |= GLFW.GLFW_MOD_CONTROL;
        if ((mods & 0x0300) != 0) glfw |= GLFW.GLFW_MOD_ALT;
        if ((mods & 0x0C00) != 0) glfw |= GLFW.GLFW_MOD_SUPER;
        if ((mods & 0x2000) != 0) glfw |= GLFW.GLFW_MOD_CAPS_LOCK;
        if ((mods & 0x1000) != 0) glfw |= GLFW.GLFW_MOD_NUM_LOCK;
        return glfw;
    }

    /** Whether a key (GLFW key code) is held. */
    public static boolean isKeyDown(int key) {
        int game = toGame(key);
        return game >= 0 && Compat.isGameKeyDown(game);
    }

    /** Whether a mouse button (GLFW numbering) is held. */
    public static boolean isMouseDown(int button) {
        //? if >=26.3 {
        /*var mouse = Minecraft.getInstance().mouseHandler;
        return switch (button) {
            case 0 -> mouse.isLeftPressed();
            case 1 -> mouse.isRightPressed();
            case 2 -> mouse.isMiddlePressed();
            default -> false;
        };
        *///?} else
        return org.lwjgl.glfw.GLFW.glfwGetMouseButton(Compat.window(), button) == GLFW.GLFW_PRESS;
    }

    /** The printable name GLFW would give a key (letters, digits, punctuation), or null. */
    public static String name(int key) {
        //? if >=26.3 {
        /*if ((key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) || (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9)) {
            return String.valueOf((char) Character.toLowerCase(key));
        }
        return switch (key) {
            case GLFW.GLFW_KEY_APOSTROPHE -> "'";
            case GLFW.GLFW_KEY_COMMA -> ",";
            case GLFW.GLFW_KEY_MINUS -> "-";
            case GLFW.GLFW_KEY_PERIOD -> ".";
            case GLFW.GLFW_KEY_SLASH -> "/";
            case GLFW.GLFW_KEY_SEMICOLON -> ";";
            case GLFW.GLFW_KEY_EQUAL -> "=";
            case GLFW.GLFW_KEY_LEFT_BRACKET -> "[";
            case GLFW.GLFW_KEY_BACKSLASH -> "\\";
            case GLFW.GLFW_KEY_RIGHT_BRACKET -> "]";
            case GLFW.GLFW_KEY_GRAVE_ACCENT -> "`";
            default -> null;
        };
        *///?} else
        return org.lwjgl.glfw.GLFW.glfwGetKeyName(key, 0);
    }
}
