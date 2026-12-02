package free.minced.compat;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** A logger for the calling class, like modern Minecraft's LogUtils (old versions log through Log4j directly). */
public final class LogUtils {
    private LogUtils() {
    }

    public static Logger getLogger() {
        return LogManager.getLogger("KeYZ Client");
    }
}
