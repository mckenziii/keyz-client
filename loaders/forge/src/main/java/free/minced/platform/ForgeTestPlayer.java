package free.minced.platform;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.common.SyncedClientOptions;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Self-test only: a server-side player with no real connection (Forge 1.21.11 has no FakePlayer).
 * Same idea as Fabric's FakePlayer: packets sent to it are dropped, it doesn't tick and can't be hurt.
 */
final class ForgeTestPlayer extends ServerPlayerEntity {
    private static final Map<UUID, ForgeTestPlayer> PLAYERS = new HashMap<>();

    static ForgeTestPlayer get(ServerWorld world, GameProfile profile) {
        return PLAYERS.computeIfAbsent(profile.id(), id -> new ForgeTestPlayer(world, profile));
    }

    private ForgeTestPlayer(ServerWorld world, GameProfile profile) {
        super(world.getServer(), world, profile, SyncedClientOptions.createDefault());
        this.networkHandler = new NoConnection(world, this);
    }

    @Override
    public void tick() {
    }

    @Override
    public boolean isInvulnerableTo(ServerWorld world, DamageSource source) {
        return true;
    }

    private static final class NoConnection extends ServerPlayNetworkHandler {
        NoConnection(ServerWorld world, ServerPlayerEntity player) {
            super(world.getServer(), new ClientConnection(NetworkSide.CLIENTBOUND), player,
                    ConnectedClientData.createDefault(player.getGameProfile(), false));
        }

        @Override
        public void send(Packet<?> packet, ChannelFutureListener listener) {
        }
    }
}
