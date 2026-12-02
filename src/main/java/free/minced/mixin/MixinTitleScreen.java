package free.minced.mixin;

import free.minced.Minced;
import free.minced.framework.screens.MainScreen;
import free.minced.modules.impl.misc.UnHook;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.URI;

import static free.minced.primary.IHolder.mc;

@Mixin(TitleScreen.class)
public class MixinTitleScreen extends Screen {
    protected MixinTitleScreen(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    public void postInitHook(CallbackInfo ci) {
        // Кастомное меню полностью отключено
        if (Minced.isOutdated) {
            Minced.isOutdated = false; // ask once per launch
            mc.setScreen(new ConfirmScreen(
                    confirm -> {
                        if (confirm) free.minced.compat.Compat.openUri(URI.create(Minced.RELEASES));
                        mc.setScreen(new TitleScreen());
                    },
                    Component.nullToEmpty(ChatFormatting.RED + "A newer version of KeYZ Client is out"), Component.nullToEmpty("Download it from the KeYZClient releases page"),
                    Component.nullToEmpty("Download"), Component.nullToEmpty("Not Now")));
        }
    }
}
