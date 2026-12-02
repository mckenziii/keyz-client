package free.minced.framework.font;

import free.minced.compat.Compat;

import net.minecraft.resources.Identifier;

public final class Texture {
    private Texture() {
    }

    public static Identifier of(String path) {
        return Compat.id("minced", validatePath(path));
    }

    public static Identifier of(Identifier i) {
        return Compat.id(i.getNamespace(), i.getPath());
    }

    static String validatePath(String path) {
        StringBuilder ret = new StringBuilder();
        for (char c : path.toLowerCase().toCharArray()) {
            if (c == '_' || c == '-' || c == '/' || c == '.' || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                ret.append(c);
            }
        }
        return ret.toString();
    }
}
