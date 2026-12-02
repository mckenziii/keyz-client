package free.minced.systems.config.api;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jbk
 */
public abstract class IConfigHandler<T> {
    public List<T> contents = new ArrayList<>();

    public List<T> getContents() {
        return this.contents;
    }

    public void setContents(List<T> contents) {
        this.contents = contents;
    }
}
