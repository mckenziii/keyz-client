package free.minced.events;



import free.minced.Minced;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.render.RenderSystemCompat;
import free.minced.modules.impl.misc.UnHook;
import free.minced.selftest.SelfTest;

import java.util.concurrent.CopyOnWriteArrayList;


public class EventCollects {

    private static final CopyOnWriteArrayList<EventLogic> registeredEvents = new CopyOnWriteArrayList<>();

    public static void call(Event event) {
        if (Minced.getInstance().getModuleHandler().get(UnHook.class).isEnabled()) return;
        boolean render3d = event instanceof Render3DEvent;
        for (EventLogic listener : registeredEvents) {
            // every module's 3D drawing starts from the same render state; one module's leftovers don't leak into the next
            if (render3d) RenderSystemCompat.reset();
            if (SelfTest.ACTIVE) {
                // self test only: record a module's error and keep going instead of crashing the game
                try {
                    listener.onEvent(event);
                } catch (Throwable t) {
                    SelfTest.reportError(listener, event, t);
                }
            } else {
                listener.onEvent(event);
            }
        }
    }

    /**
     * Only once per listener: loading a config calls setEnabled(true) on modules that are already on, which used to
     * register them twice, so every event ran twice and turning the module off left one copy still running.
     */
    public static void registerListener(EventLogic klassListener) {
        registeredEvents.addIfAbsent(klassListener);
    }

    public static void unRegisterListener(EventLogic klassListener) {
        registeredEvents.remove(klassListener);
    }


}
