package free.minced.framework.font;

import net.minecraft.resources.Identifier;

public final class Texture {
    private Texture() {
    }

    public static Identifier of(String path) {
        return Identifier.fromNamespaceAndPath("minced", validatePath(path));
    }

    public static Identifier of(Identifier i) {
        return Identifier.fromNamespaceAndPath(i.getNamespace(), i.getPath());
    }

    static String validatePath(String path) {
        if (Identifier.isValidPath(path)) {
            return path;
        }
        StringBuilder ret = new StringBuilder();
        for (char c : path.toLowerCase().toCharArray()) {
            if (Identifier.validPathChar(c)) {
                ret.append(c);
            }
        }
        return ret.toString();
    }
}
