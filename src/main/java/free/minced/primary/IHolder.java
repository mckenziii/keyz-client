package free.minced.primary;

import free.minced.Minced;
import free.minced.framework.interfaces.InterfaceScreen;
import free.minced.mixin.accesors.IClientWorldMixin;
import free.minced.systems.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.network.protocol.Packet;

public interface IHolder {

    Minecraft mc = Minecraft.getInstance();
    AdjustedDisplay sr = new AdjustedDisplay();

    static boolean fullNullCheck() {
        return mc.player == null || mc.level == null;
    }

    default Theme getTheme() {
        return Minced.getInstance().getThemeHandler().getTheme();
    }

    default void setTheme(Theme theme) {
        Minced.getInstance().getThemeHandler().setTheme(theme);
    }

    static void sendPacket(Packet<?> packet) {
        if (mc.getConnection() == null) return;

        mc.getConnection().getConnection().send(packet); // = sendPacket, which NeoForge renames
    }

    static void sendSequencedPacket(PredictiveAction packetCreator) {
        if (mc.getConnection() == null || mc.level == null) return;
        try (BlockStatePredictionHandler pendingUpdateManager = ((IClientWorldMixin) mc.level).getPendingUpdateManager().startPredicting()){
            int i = pendingUpdateManager.currentSequence();
            mc.getConnection().getConnection().send(packetCreator.predict(i));
        }
    }
    default InterfaceScreen getClickGUI() {
        return Minced.getInstance().getInterfaceScreen();
    }


}