package free.minced.framework.font;

import net.minecraft.util.Identifier;

public final class Texture {
    private Texture() {
    }

    public static Identifier of(String path) {
        return Identifier.of("minced", validatePath(path));
    }

    public static Identifier of(Identifier i) {
        return Identifier.of(i.getNamespace(), i.getPath());
    }

    static String validatePath(String path) {
        if (Identifier.isPathValid(path)) {
            return path;
        }
        StringBuilder ret = new StringBuilder();
        for (char c : path.toLowerCase().toCharArray()) {
            if (Identifier.isPathCharacterValid(c)) {
                ret.append(c);
            }
        }
        return ret.toString();
    }
}
