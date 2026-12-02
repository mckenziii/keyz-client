package free.minced.modules.impl.movement;

import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.NumberSetting;

@ModuleDescriptor(name = "Timer", category = ModuleCategory.MOVEMENT)
public class TimerModule extends Module {

    public final NumberSetting speed = new NumberSetting("Speed", this, 0.5, 0.1, 10, 0.1);

    private static TimerModule instance;

    public TimerModule() {
        instance = this;
    }

    /** The game speed: the Speed setting while Timer is on, else 1 (read by the tick timer mixin in free.minced.mixin.movement). */
    public static float gameSpeed() {
        TimerModule timer = instance;
        return timer != null && timer.isEnabled() ? timer.speed.getValue().floatValue() : 1.0F;
    }
}
