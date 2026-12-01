package free.minced.mixin;

import free.minced.Minced;
import free.minced.framework.screens.MainScreen;
import free.minced.modules.impl.misc.UnHook;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.URI;

import static free.minced.primary.IHolder.mc;

@Mixin(TitleScreen.class)
public class MixinTitleScreen extends Screen {
    protected MixinTitleScreen(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    public void postInitHook(CallbackInfo ci) {
        // Кастомное меню полностью отключено
        if (Minced.isOutdated) {
            Minced.isOutdated = false; // ask once per launch
            mc.setScreen(new ConfirmScreen(
                    confirm -> {
                        if (confirm) Util.getOperatingSystem().open(URI.create(Minced.RELEASES));
                        mc.setScreen(new TitleScreen());
                    },
                    Text.of(Formatting.RED + "A newer version of KeYZ Client is out"), Text.of("Download it from the KeYZClient releases page"),
                    Text.of("Download"), Text.of("Not Now")));
        }
    }
}
