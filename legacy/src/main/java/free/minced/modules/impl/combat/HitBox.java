package free.minced.modules.impl.combat;


import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.NumberSetting;

/** Wider hitboxes for other living entities (the Entity mixin in free.minced.mixin.combat applies it). */
@ModuleDescriptor(name = "HitBox", category = ModuleCategory.COMBAT)
public class HitBox extends Module {
    public final NumberSetting size = new NumberSetting("Size", this, 0.2f,0.1f,2f,0.1f);

    private static HitBox instance;

    public HitBox() {
        instance = this;
    }

    /** How much wider other entities' boxes are right now, 0 while HitBox is off (read for every box lookup). */
    public static float activeSize() {
        HitBox hitBox = instance;
        return hitBox != null && hitBox.isEnabled() ? hitBox.size.getValue().floatValue() : 0.0F;
    }
}
