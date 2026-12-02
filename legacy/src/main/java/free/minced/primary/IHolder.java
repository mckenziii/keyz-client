package free.minced.primary;

import free.minced.Minced;
import free.minced.framework.interfaces.InterfaceScreen;
import free.minced.systems.theme.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.Packet;

public interface IHolder {

    MinecraftClient mc = MinecraftClient.getInstance();
    AdjustedDisplay sr = new AdjustedDisplay();

    static boolean fullNullCheck() {
        return mc.player == null || mc.world == null;
    }

    default Theme getTheme() {
        return Minced.getInstance().getThemeHandler().getTheme();
    }

    default void setTheme(Theme theme) {
        Minced.getInstance().getThemeHandler().setTheme(theme);
    }

    static void sendPacket(Packet<?> packet) {
        if (mc.getNetworkHandler() == null) return;

        mc.getNetworkHandler().getConnection().send(packet); // = sendPacket, which NeoForge renames
    }

    /**
     * Sends a packet built for a block-update sequence number. Old Minecraft has no sequence numbers, so the
     * creator gets 0.
     */
    static void sendSequencedPacket(java.util.function.IntFunction<Packet<?>> packetCreator) {
        if (mc.getNetworkHandler() == null || mc.world == null) return;
        mc.getNetworkHandler().getConnection().send(packetCreator.apply(0));
    }

    default InterfaceScreen getClickGUI() {
        return Minced.getInstance().getInterfaceScreen();
    }


}