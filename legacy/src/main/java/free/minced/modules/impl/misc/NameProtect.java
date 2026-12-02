package free.minced.modules.impl.misc;

import free.minced.compat.Compat;

import free.minced.Minced;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.StringSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

/** Shows a name of your choice instead of yours (and, with Hide Friends, your friends') in all text the game draws. */
@ModuleDescriptor(name = "NameProtect", category = ModuleCategory.MISC)
public class NameProtect extends Module {
    public final BooleanSetting hideFriends = new BooleanSetting("Hide Friends", this, false);
    private final StringSetting name = new StringSetting("Message", this, "KeYZ Client", 12);


    public static String getCustomName() {
        return Minced.getInstance().getModuleHandler().get(NameProtect.class).isEnabled() ?
                Minced.getInstance().getModuleHandler().get(NameProtect.class).name.getText().replaceAll("&", "§")
                : Compat.profileName(Compat.gameProfile());
    }

    public static String getCustomName(PlayerEntity entity) {
        return Minced.getInstance().getModuleHandler().get(NameProtect.class).isEnabled() ?
                Minced.getInstance().getModuleHandler().get(NameProtect.class).name.getText().replaceAll("&", "§")
                : Compat.profileName(entity.getGameProfile());
    }

    /**
     * Text the game is about to draw (or measure), with your name, and with Hide Friends your friends' names too,
     * replaced. Called by the text renderer hook (free.minced.mixin.misc.MixinTextRenderer) for every string.
     */
    public static String protect(String text) {
        // in the menus (no player) nothing is replaced, and nothing is looked up while the game is still loading
        MinecraftClient mc = MinecraftClient.getInstance();
        if (text == null || text.isEmpty() || mc == null || mc.player == null || mc.getSession() == null) return text;
        NameProtect module = MiscHooks.nameProtect();
        if (module == null || !module.isEnabled()) return text;

        String custom = module.name.getText().replaceAll("&", "§");
        String me = mc.getSession().getUsername();
        String out = me == null || me.isEmpty() ? text : text.replace(me, custom);
        if (module.hideFriends.isEnabled()) {
            for (String friend : Minced.getInstance().getPartnerHandler().getFriends()) {
                if (friend != null && !friend.isEmpty()) out = out.replace(friend, custom);
            }
        }
        return out;
    }
}
