package free.minced.mixin;

import free.minced.Minced;
import free.minced.modules.impl.misc.NameProtect;
import net.minecraft.util.StringDecomposer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import static free.minced.primary.IHolder.mc;

@Mixin(value = {StringDecomposer.class})
public class MixinTextVisitFactory {
    @ModifyArg(at = @At(value = "INVOKE", target = "Lnet/minecraft/util/StringDecomposer;iterateFormatted(Ljava/lang/String;ILnet/minecraft/network/chat/Style;Lnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z", ordinal = 0), method = {"iterateFormatted(Ljava/lang/String;ILnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z" }, index = 0)
    private static String adjustText(String text) {
        return protect(text);
    }

    @Unique
    private static String protect(String string) {
        NameProtect m4 = Minced.getInstance().getModuleHandler().get(NameProtect.class);
        if (m4 == null ||  !m4.isEnabled() || mc.player == null)
            return string;

        // your name, and with "Hide Friends" your friends' names too (that check was backwards and never replaced them)
        String me = mc.getUser().getName();
        String out = string.replace(me, NameProtect.getCustomName());
        if (m4.hideFriends.isEnabled()) {
            for (String friend : Minced.getInstance().getPartnerHandler().getFriends()) {
                if (friend != null && !friend.isEmpty()) out = out.replace(friend, NameProtect.getCustomName());
            }
        }
        return out;
    }
}
