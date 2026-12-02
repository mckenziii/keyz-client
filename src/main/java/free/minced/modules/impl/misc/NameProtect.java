package free.minced.modules.impl.misc;

import free.minced.compat.Compat;

import free.minced.Minced;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.StringSetting;
import net.minecraft.world.entity.player.Player;

@ModuleDescriptor(name = "NameProtect", category = ModuleCategory.MISC)
public class NameProtect extends Module {
    public final BooleanSetting hideFriends = new BooleanSetting("Hide Friends", this, false);
    private final StringSetting name = new StringSetting("Message", this, "KeYZ Client", 12);


    public static String getCustomName() {
        return Minced.getInstance().getModuleHandler().get(NameProtect.class).isEnabled() ?
                Minced.getInstance().getModuleHandler().get(NameProtect.class).name.getText().replaceAll("&", "\u00a7")
                : Compat.profileName(Compat.gameProfile());
    }

    public static String getCustomName(Player entity) {
        return Minced.getInstance().getModuleHandler().get(NameProtect.class).isEnabled() ?
                Minced.getInstance().getModuleHandler().get(NameProtect.class).name.getText().replaceAll("&", "\u00a7")
                : Compat.profileName(entity.getGameProfile());
    }
}