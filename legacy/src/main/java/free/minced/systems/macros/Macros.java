package free.minced.systems.macros;

/**
 * @author jbk
 * @since 01.01.2024
 */
public class Macros {
    private final String name;
    private final String message;
    private int key;

    public Macros(String name, int key, String message) {
        this.name = name;
        this.message = message;
        this.key = key;
    }

    public String getName() {
        return this.name;
    }

    public String getMessage() {
        return this.message;
    }

    public int getKey() {
        return this.key;
    }

    public void setKey(int key) {
        this.key = key;
    }
}
