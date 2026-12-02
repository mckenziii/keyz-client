package free.minced.compat;

import java.util.HashMap;
import java.util.Map;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * The GLFW key and mouse constants modern Minecraft (and KeYZ's settings and saved key binds) use, on LWJGL 2.
 * KeYZ keeps every key as a GLFW key code; {@link #fromLwjgl} and {@link #toLwjgl} convert at the input hooks.
 */
public final class GLFW {
    private GLFW() {
    }

    public static final int GLFW_RELEASE = 0;
    public static final int GLFW_PRESS = 1;
    public static final int GLFW_REPEAT = 2;
    public static final int GLFW_KEY_UNKNOWN = -1;
    public static final int GLFW_MOUSE_BUTTON_LEFT = 0;
    public static final int GLFW_MOUSE_BUTTON_RIGHT = 1;
    public static final int GLFW_MOUSE_BUTTON_MIDDLE = 2;
    public static final int GLFW_MOUSE_BUTTON_4 = 3;
    public static final int GLFW_MOUSE_BUTTON_5 = 4;
    public static final int GLFW_MOD_SHIFT = 1;
    public static final int GLFW_MOD_CONTROL = 2;
    public static final int GLFW_MOD_ALT = 4;
    public static final int GLFW_MOD_SUPER = 8;
    public static final int GLFW_KEY_SPACE = 32;
    public static final int GLFW_KEY_APOSTROPHE = 39;
    public static final int GLFW_KEY_COMMA = 44;
    public static final int GLFW_KEY_MINUS = 45;
    public static final int GLFW_KEY_PERIOD = 46;
    public static final int GLFW_KEY_SLASH = 47;
    public static final int GLFW_KEY_SEMICOLON = 59;
    public static final int GLFW_KEY_EQUAL = 61;
    public static final int GLFW_KEY_LEFT_BRACKET = 91;
    public static final int GLFW_KEY_BACKSLASH = 92;
    public static final int GLFW_KEY_RIGHT_BRACKET = 93;
    public static final int GLFW_KEY_GRAVE_ACCENT = 96;
    public static final int GLFW_KEY_ESCAPE = 256;
    public static final int GLFW_KEY_ENTER = 257;
    public static final int GLFW_KEY_TAB = 258;
    public static final int GLFW_KEY_BACKSPACE = 259;
    public static final int GLFW_KEY_INSERT = 260;
    public static final int GLFW_KEY_DELETE = 261;
    public static final int GLFW_KEY_RIGHT = 262;
    public static final int GLFW_KEY_LEFT = 263;
    public static final int GLFW_KEY_DOWN = 264;
    public static final int GLFW_KEY_UP = 265;
    public static final int GLFW_KEY_PAGE_UP = 266;
    public static final int GLFW_KEY_PAGE_DOWN = 267;
    public static final int GLFW_KEY_HOME = 268;
    public static final int GLFW_KEY_END = 269;
    public static final int GLFW_KEY_CAPS_LOCK = 280;
    public static final int GLFW_KEY_SCROLL_LOCK = 281;
    public static final int GLFW_KEY_NUM_LOCK = 282;
    public static final int GLFW_KEY_PRINT_SCREEN = 283;
    public static final int GLFW_KEY_PAUSE = 284;
    public static final int GLFW_KEY_KP_DECIMAL = 330;
    public static final int GLFW_KEY_KP_DIVIDE = 331;
    public static final int GLFW_KEY_KP_MULTIPLY = 332;
    public static final int GLFW_KEY_KP_SUBTRACT = 333;
    public static final int GLFW_KEY_KP_ADD = 334;
    public static final int GLFW_KEY_KP_ENTER = 335;
    public static final int GLFW_KEY_KP_EQUAL = 336;
    public static final int GLFW_KEY_LEFT_SHIFT = 340;
    public static final int GLFW_KEY_LEFT_CONTROL = 341;
    public static final int GLFW_KEY_LEFT_ALT = 342;
    public static final int GLFW_KEY_LEFT_SUPER = 343;
    public static final int GLFW_KEY_RIGHT_SHIFT = 344;
    public static final int GLFW_KEY_RIGHT_CONTROL = 345;
    public static final int GLFW_KEY_RIGHT_ALT = 346;
    public static final int GLFW_KEY_RIGHT_SUPER = 347;
    public static final int GLFW_KEY_MENU = 348;
    public static final int GLFW_KEY_A = 65;
    public static final int GLFW_KEY_B = 66;
    public static final int GLFW_KEY_C = 67;
    public static final int GLFW_KEY_D = 68;
    public static final int GLFW_KEY_E = 69;
    public static final int GLFW_KEY_F = 70;
    public static final int GLFW_KEY_G = 71;
    public static final int GLFW_KEY_H = 72;
    public static final int GLFW_KEY_I = 73;
    public static final int GLFW_KEY_J = 74;
    public static final int GLFW_KEY_K = 75;
    public static final int GLFW_KEY_L = 76;
    public static final int GLFW_KEY_M = 77;
    public static final int GLFW_KEY_N = 78;
    public static final int GLFW_KEY_O = 79;
    public static final int GLFW_KEY_P = 80;
    public static final int GLFW_KEY_Q = 81;
    public static final int GLFW_KEY_R = 82;
    public static final int GLFW_KEY_S = 83;
    public static final int GLFW_KEY_T = 84;
    public static final int GLFW_KEY_U = 85;
    public static final int GLFW_KEY_V = 86;
    public static final int GLFW_KEY_W = 87;
    public static final int GLFW_KEY_X = 88;
    public static final int GLFW_KEY_Y = 89;
    public static final int GLFW_KEY_Z = 90;
    public static final int GLFW_KEY_0 = 48;
    public static final int GLFW_KEY_1 = 49;
    public static final int GLFW_KEY_2 = 50;
    public static final int GLFW_KEY_3 = 51;
    public static final int GLFW_KEY_4 = 52;
    public static final int GLFW_KEY_5 = 53;
    public static final int GLFW_KEY_6 = 54;
    public static final int GLFW_KEY_7 = 55;
    public static final int GLFW_KEY_8 = 56;
    public static final int GLFW_KEY_9 = 57;
    public static final int GLFW_KEY_F1 = 290;
    public static final int GLFW_KEY_F2 = 291;
    public static final int GLFW_KEY_F3 = 292;
    public static final int GLFW_KEY_F4 = 293;
    public static final int GLFW_KEY_F5 = 294;
    public static final int GLFW_KEY_F6 = 295;
    public static final int GLFW_KEY_F7 = 296;
    public static final int GLFW_KEY_F8 = 297;
    public static final int GLFW_KEY_F9 = 298;
    public static final int GLFW_KEY_F10 = 299;
    public static final int GLFW_KEY_F11 = 300;
    public static final int GLFW_KEY_F12 = 301;
    public static final int GLFW_KEY_F13 = 302;
    public static final int GLFW_KEY_F14 = 303;
    public static final int GLFW_KEY_F15 = 304;
    public static final int GLFW_KEY_KP_0 = 320;
    public static final int GLFW_KEY_KP_1 = 321;
    public static final int GLFW_KEY_KP_2 = 322;
    public static final int GLFW_KEY_KP_3 = 323;
    public static final int GLFW_KEY_KP_4 = 324;
    public static final int GLFW_KEY_KP_5 = 325;
    public static final int GLFW_KEY_KP_6 = 326;
    public static final int GLFW_KEY_KP_7 = 327;
    public static final int GLFW_KEY_KP_8 = 328;
    public static final int GLFW_KEY_KP_9 = 329;

    private static final Map<Integer, Integer> TO_LWJGL = new HashMap<>();
    private static final Map<Integer, Integer> FROM_LWJGL = new HashMap<>();

    private static void map(int glfw, int lwjgl) {
        TO_LWJGL.put(glfw, lwjgl);
        FROM_LWJGL.put(lwjgl, glfw);
    }

    static {
        map(GLFW_KEY_SPACE, Keyboard.KEY_SPACE);
        map(GLFW_KEY_APOSTROPHE, Keyboard.KEY_APOSTROPHE);
        map(GLFW_KEY_COMMA, Keyboard.KEY_COMMA);
        map(GLFW_KEY_MINUS, Keyboard.KEY_MINUS);
        map(GLFW_KEY_PERIOD, Keyboard.KEY_PERIOD);
        map(GLFW_KEY_SLASH, Keyboard.KEY_SLASH);
        map(GLFW_KEY_SEMICOLON, Keyboard.KEY_SEMICOLON);
        map(GLFW_KEY_EQUAL, Keyboard.KEY_EQUALS);
        map(GLFW_KEY_LEFT_BRACKET, Keyboard.KEY_LBRACKET);
        map(GLFW_KEY_BACKSLASH, Keyboard.KEY_BACKSLASH);
        map(GLFW_KEY_RIGHT_BRACKET, Keyboard.KEY_RBRACKET);
        map(GLFW_KEY_GRAVE_ACCENT, Keyboard.KEY_GRAVE);
        map(GLFW_KEY_ESCAPE, Keyboard.KEY_ESCAPE);
        map(GLFW_KEY_ENTER, Keyboard.KEY_RETURN);
        map(GLFW_KEY_TAB, Keyboard.KEY_TAB);
        map(GLFW_KEY_BACKSPACE, Keyboard.KEY_BACK);
        map(GLFW_KEY_INSERT, Keyboard.KEY_INSERT);
        map(GLFW_KEY_DELETE, Keyboard.KEY_DELETE);
        map(GLFW_KEY_RIGHT, Keyboard.KEY_RIGHT);
        map(GLFW_KEY_LEFT, Keyboard.KEY_LEFT);
        map(GLFW_KEY_DOWN, Keyboard.KEY_DOWN);
        map(GLFW_KEY_UP, Keyboard.KEY_UP);
        map(GLFW_KEY_PAGE_UP, Keyboard.KEY_PRIOR);
        map(GLFW_KEY_PAGE_DOWN, Keyboard.KEY_NEXT);
        map(GLFW_KEY_HOME, Keyboard.KEY_HOME);
        map(GLFW_KEY_END, Keyboard.KEY_END);
        map(GLFW_KEY_CAPS_LOCK, Keyboard.KEY_CAPITAL);
        map(GLFW_KEY_SCROLL_LOCK, Keyboard.KEY_SCROLL);
        map(GLFW_KEY_NUM_LOCK, Keyboard.KEY_NUMLOCK);
        map(GLFW_KEY_PRINT_SCREEN, Keyboard.KEY_SYSRQ);
        map(GLFW_KEY_PAUSE, Keyboard.KEY_PAUSE);
        map(GLFW_KEY_KP_DECIMAL, Keyboard.KEY_DECIMAL);
        map(GLFW_KEY_KP_DIVIDE, Keyboard.KEY_DIVIDE);
        map(GLFW_KEY_KP_MULTIPLY, Keyboard.KEY_MULTIPLY);
        map(GLFW_KEY_KP_SUBTRACT, Keyboard.KEY_SUBTRACT);
        map(GLFW_KEY_KP_ADD, Keyboard.KEY_ADD);
        map(GLFW_KEY_KP_ENTER, Keyboard.KEY_NUMPADENTER);
        map(GLFW_KEY_KP_EQUAL, Keyboard.KEY_NUMPADEQUALS);
        map(GLFW_KEY_LEFT_SHIFT, Keyboard.KEY_LSHIFT);
        map(GLFW_KEY_LEFT_CONTROL, Keyboard.KEY_LCONTROL);
        map(GLFW_KEY_LEFT_ALT, Keyboard.KEY_LMENU);
        map(GLFW_KEY_LEFT_SUPER, Keyboard.KEY_LMETA);
        map(GLFW_KEY_RIGHT_SHIFT, Keyboard.KEY_RSHIFT);
        map(GLFW_KEY_RIGHT_CONTROL, Keyboard.KEY_RCONTROL);
        map(GLFW_KEY_RIGHT_ALT, Keyboard.KEY_RMENU);
        map(GLFW_KEY_RIGHT_SUPER, Keyboard.KEY_RMETA);
        map(GLFW_KEY_MENU, Keyboard.KEY_APPS);
        map(GLFW_KEY_A, Keyboard.KEY_A);
        map(GLFW_KEY_B, Keyboard.KEY_B);
        map(GLFW_KEY_C, Keyboard.KEY_C);
        map(GLFW_KEY_D, Keyboard.KEY_D);
        map(GLFW_KEY_E, Keyboard.KEY_E);
        map(GLFW_KEY_F, Keyboard.KEY_F);
        map(GLFW_KEY_G, Keyboard.KEY_G);
        map(GLFW_KEY_H, Keyboard.KEY_H);
        map(GLFW_KEY_I, Keyboard.KEY_I);
        map(GLFW_KEY_J, Keyboard.KEY_J);
        map(GLFW_KEY_K, Keyboard.KEY_K);
        map(GLFW_KEY_L, Keyboard.KEY_L);
        map(GLFW_KEY_M, Keyboard.KEY_M);
        map(GLFW_KEY_N, Keyboard.KEY_N);
        map(GLFW_KEY_O, Keyboard.KEY_O);
        map(GLFW_KEY_P, Keyboard.KEY_P);
        map(GLFW_KEY_Q, Keyboard.KEY_Q);
        map(GLFW_KEY_R, Keyboard.KEY_R);
        map(GLFW_KEY_S, Keyboard.KEY_S);
        map(GLFW_KEY_T, Keyboard.KEY_T);
        map(GLFW_KEY_U, Keyboard.KEY_U);
        map(GLFW_KEY_V, Keyboard.KEY_V);
        map(GLFW_KEY_W, Keyboard.KEY_W);
        map(GLFW_KEY_X, Keyboard.KEY_X);
        map(GLFW_KEY_Y, Keyboard.KEY_Y);
        map(GLFW_KEY_Z, Keyboard.KEY_Z);
        map(GLFW_KEY_0, Keyboard.KEY_0);
        map(GLFW_KEY_1, Keyboard.KEY_1);
        map(GLFW_KEY_2, Keyboard.KEY_2);
        map(GLFW_KEY_3, Keyboard.KEY_3);
        map(GLFW_KEY_4, Keyboard.KEY_4);
        map(GLFW_KEY_5, Keyboard.KEY_5);
        map(GLFW_KEY_6, Keyboard.KEY_6);
        map(GLFW_KEY_7, Keyboard.KEY_7);
        map(GLFW_KEY_8, Keyboard.KEY_8);
        map(GLFW_KEY_9, Keyboard.KEY_9);
        map(GLFW_KEY_F1, Keyboard.KEY_F1);
        map(GLFW_KEY_F2, Keyboard.KEY_F2);
        map(GLFW_KEY_F3, Keyboard.KEY_F3);
        map(GLFW_KEY_F4, Keyboard.KEY_F4);
        map(GLFW_KEY_F5, Keyboard.KEY_F5);
        map(GLFW_KEY_F6, Keyboard.KEY_F6);
        map(GLFW_KEY_F7, Keyboard.KEY_F7);
        map(GLFW_KEY_F8, Keyboard.KEY_F8);
        map(GLFW_KEY_F9, Keyboard.KEY_F9);
        map(GLFW_KEY_F10, Keyboard.KEY_F10);
        map(GLFW_KEY_F11, Keyboard.KEY_F11);
        map(GLFW_KEY_F12, Keyboard.KEY_F12);
        map(GLFW_KEY_F13, Keyboard.KEY_F13);
        map(GLFW_KEY_F14, Keyboard.KEY_F14);
        map(GLFW_KEY_F15, Keyboard.KEY_F15);
        map(GLFW_KEY_KP_0, Keyboard.KEY_NUMPAD0);
        map(GLFW_KEY_KP_1, Keyboard.KEY_NUMPAD1);
        map(GLFW_KEY_KP_2, Keyboard.KEY_NUMPAD2);
        map(GLFW_KEY_KP_3, Keyboard.KEY_NUMPAD3);
        map(GLFW_KEY_KP_4, Keyboard.KEY_NUMPAD4);
        map(GLFW_KEY_KP_5, Keyboard.KEY_NUMPAD5);
        map(GLFW_KEY_KP_6, Keyboard.KEY_NUMPAD6);
        map(GLFW_KEY_KP_7, Keyboard.KEY_NUMPAD7);
        map(GLFW_KEY_KP_8, Keyboard.KEY_NUMPAD8);
        map(GLFW_KEY_KP_9, Keyboard.KEY_NUMPAD9);
    }

    /** The GLFW key code of an LWJGL 2 key code, or GLFW_KEY_UNKNOWN. */
    public static int fromLwjgl(int lwjgl) {
        Integer glfw = FROM_LWJGL.get(lwjgl);
        return glfw == null ? GLFW_KEY_UNKNOWN : glfw;
    }

    /** The LWJGL 2 key code of a GLFW key code, or Keyboard.KEY_NONE. */
    public static int toLwjgl(int glfw) {
        Integer lwjgl = TO_LWJGL.get(glfw);
        return lwjgl == null ? Keyboard.KEY_NONE : lwjgl;
    }

    /** The GLFW modifier bits for the modifier keys held now. */
    public static int modifiers() {
        int mods = 0;
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) mods |= GLFW_MOD_SHIFT;
        if (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)) mods |= GLFW_MOD_CONTROL;
        if (Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) mods |= GLFW_MOD_ALT;
        if (Keyboard.isKeyDown(Keyboard.KEY_LMETA) || Keyboard.isKeyDown(Keyboard.KEY_RMETA)) mods |= GLFW_MOD_SUPER;
        return mods;
    }

    /** GLFW_PRESS if the key (a GLFW key code) is held; the window argument is ignored. */
    public static int glfwGetKey(long window, int key) {
        int lwjgl = toLwjgl(key);
        return lwjgl != Keyboard.KEY_NONE && Keyboard.isCreated() && Keyboard.isKeyDown(lwjgl) ? GLFW_PRESS : GLFW_RELEASE;
    }

    /** GLFW_PRESS if the mouse button is held; the window argument is ignored. */
    public static int glfwGetMouseButton(long window, int button) {
        return Mouse.isCreated() && button >= 0 && button < Mouse.getButtonCount() && Mouse.isButtonDown(button) ? GLFW_PRESS : GLFW_RELEASE;
    }

    /** The key's printable name, like GLFW (lower case letters and symbols), or null for keys without one. */
    public static String glfwGetKeyName(int key, int scancode) {
        if (key >= 32 && key <= 96 && key != GLFW_KEY_SPACE) {
            return String.valueOf((char) Character.toLowerCase(key));
        }
        if (key >= GLFW_KEY_KP_0 && key <= GLFW_KEY_KP_9) {
            return String.valueOf(key - GLFW_KEY_KP_0);
        }
        return null;
    }
}
