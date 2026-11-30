package free.minced.framework.render;

import free.minced.primary.IHolder;

import java.lang.reflect.Field;

public final class InputCompat implements IHolder {

    private static Field movementForwardField;
    private static Field movementSidewaysField;
    private static Field movementXField;
    private static Field movementYField;

    static {
        discoverFields();
    }

    private static boolean discovered = false;

    private static void discoverFields() {
        if (discovered) return;
        discovered = true;
        if (mc.player == null) return;
        Object input = mc.player.input;
        if (input == null) return;
        for (Field f : input.getClass().getDeclaredFields()) {
            Class<?> t = f.getType();
            String n = f.getName().toLowerCase();
            if (movementForwardField == null && (t == float.class || t == double.class) && (n.contains("forward") || n.contains("movement"))) {
                movementForwardField = f;
                movementForwardField.setAccessible(true);
            }
            if (movementSidewaysField == null && (t == float.class || t == double.class) && (n.contains("sideways") || n.contains("strafe"))) {
                movementSidewaysField = f;
                movementSidewaysField.setAccessible(true);
            }
            if (movementXField == null && (t == float.class || t == double.class) && n.equals("x")) {
                movementXField = f;
                movementXField.setAccessible(true);
            }
            if (movementYField == null && (t == float.class || t == double.class) && n.equals("y")) {
                movementYField = f;
                movementYField.setAccessible(true);
            }
        }
    }

    public static float getMovementForward() {
        discoverFields();
        if (movementForwardField != null && mc.player != null) {
            try { return ((Number) movementForwardField.get(mc.player.input)).floatValue(); } catch (Throwable ignored) {}
        }
        return 0;
    }

    public static float getMovementSideways() {
        discoverFields();
        if (movementSidewaysField != null && mc.player != null) {
            try { return ((Number) movementSidewaysField.get(mc.player.input)).floatValue(); } catch (Throwable ignored) {}
        }
        return 0;
    }

    public static float getMovementX() {
        discoverFields();
        if (movementXField != null && mc.player != null) {
            try { return ((Number) movementXField.get(mc.player.input)).floatValue(); } catch (Throwable ignored) {}
        }
        return 0;
    }

    public static float getMovementY() {
        discoverFields();
        if (movementYField != null && mc.player != null) {
            try { return ((Number) movementYField.get(mc.player.input)).floatValue(); } catch (Throwable ignored) {}
        }
        return 0;
    }

    public static void setMovementX(float v) {
        discoverFields();
        if (movementXField != null && mc.player != null) {
            try { movementXField.set(mc.player.input, v); } catch (Throwable ignored) {}
        }
    }

    public static void setMovementY(float v) {
        discoverFields();
        if (movementYField != null && mc.player != null) {
            try { movementYField.set(mc.player.input, v); } catch (Throwable ignored) {}
        }
    }

    public static void setMovementForward(float v) {
        discoverFields();
        if (movementForwardField != null && mc.player != null) {
            try { movementForwardField.set(mc.player.input, v); } catch (Throwable ignored) {}
        }
    }

    public static void setMovementSideways(float v) {
        discoverFields();
        if (movementSidewaysField != null && mc.player != null) {
            try { movementSidewaysField.set(mc.player.input, v); } catch (Throwable ignored) {}
        }
    }
}
