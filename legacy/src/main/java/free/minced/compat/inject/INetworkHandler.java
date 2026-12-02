package free.minced.compat.inject;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.network.ClientConnection;

/** Modern Minecraft's ClientPlayNetworkHandler methods on old Minecraft (see {@link IEntity}). */
public interface INetworkHandler {
    default ClientPlayNetworkHandler keyz$handler() {
        return (ClientPlayNetworkHandler) (Object) this;
    }

    default ClientConnection getConnection() { return keyz$handler().getClientConnection(); }

    default ServerInfo getServerInfo() { return MinecraftClient.getInstance().getCurrentServerEntry(); }

    /** Sends a chat message (or a command, starting with /) as the player. */
    default void sendChatMessage(String message) { MinecraftClient.getInstance().player.sendChatMessage(message); }

    /** Sends a command, without its leading /. */
    default void sendChatCommand(String command) { this.sendChatMessage("/" + command); }
}
