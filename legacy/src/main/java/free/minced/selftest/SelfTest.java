package free.minced.selftest;

import free.minced.events.EventLogic;

/** KeYZ's in-game self test; see {@link LegacySelfTest}. */
public final class SelfTest {
    /** -Dkeyz.selftest=true, or a selftest.txt in the game folder (for launchers that keep their own JVM arguments). */
    public static final boolean ACTIVE = Boolean.getBoolean("keyz.selftest")
            || java.nio.file.Files.exists(free.minced.platform.Platform.gameDir().resolve("selftest.txt"));

    private SelfTest() {
    }

    public static void start() {
        LegacySelfTest.start();
    }

    public static void onClientTick() {
        LegacySelfTest.onClientTick();
    }

    /** @param event the event being handled, or a String saying what ran (e.g. "BseFndr event") */
    public static void reportError(EventLogic listener, Object event, Throwable error) {
        LegacySelfTest.moduleError(listener, event, error);
    }
}
