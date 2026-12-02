package free.minced.modules.impl.misc;

import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.player.PacketEvent;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.movement.Scaffold;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.network.packet.c2s.play.KeepAliveC2SPacket;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

@ModuleDescriptor(name = "PingSpoof", category = ModuleCategory.MISC)
public class PingSpoof extends Module {
    public final NumberSetting ping = new NumberSetting("Ping", this, 500.0F, 1.0F, 1500.0F, 1.0F);
    public final BooleanSetting scaffoldOnly = new BooleanSetting("Scaffold only", this, false);
    /** Held keep-alives and when they were held (fastutil, used before, isn't in 1.8.9). */
    private final Map<KeepAliveC2SPacket, Long> packets = new LinkedHashMap<>();
    /**
     * Held keep-alives belong to one connection; sending them on another one gets you kicked for a wrong id.
     */
    private Object connection;

    @Override
    public void onEvent(Event e) {
        Object current = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getConnection();
        if (current != connection) {
            packets.clear();
            connection = current;
        }
        if (e instanceof PacketEvent.Send event) {
            // "Scaffold only" limits holding new keep-alives, never sending held ones (the server kicks after 15 s)
            if (scaffoldOnly.isEnabled() && !Minced.getInstance().getModuleHandler().get(Scaffold.class).isEnabled()) return;
            if (mc.player == null || mc.world == null) return;
            if (event.getPacket() instanceof KeepAliveC2SPacket packet) {
                if (!this.packets.isEmpty() && new HashSet<>(this.packets.keySet()).contains(packet)) {
                    this.packets.remove(packet);
                    return;
                }
                this.packets.put(packet, System.currentTimeMillis());
                event.setCancel(true);
            }
        }
        if (e instanceof PacketEvent.Receive event) {
            if (mc.player == null || mc.world == null) return;
            for (KeepAliveC2SPacket packet : new HashSet<>(this.packets.keySet())) {
                Long heldSince = this.packets.get(packet); // null if it was sent meanwhile
                if (heldSince != null && heldSince + ping.getValue().longValue() <= System.currentTimeMillis()) {
                    free.minced.primary.IHolder.sendPacket(packet);
                    break;
                }
            }
        }
    }

    /**
     * Always unregister, then send every held keep-alive (not just the ones already due) and forget them.
     * The early returns used to skip super.onDisable(), so PingSpoof kept running while shown as off, and
     * dropped keep-alives got you kicked for timing out.
     */
    @Override
    public void onDisable() {
        super.onDisable();
        if (mc.getNetworkHandler() != null && mc.getNetworkHandler().getConnection() == connection) {
            for (KeepAliveC2SPacket packet : new HashSet<>(this.packets.keySet())) {
                free.minced.primary.IHolder.sendPacket(packet);
            }
        }
        this.packets.clear();
    }

    public NumberSetting getPing() {
        return this.ping;
    }

    public BooleanSetting getScaffoldOnly() {
        return this.scaffoldOnly;
    }

    public Map<KeepAliveC2SPacket, Long> getPackets() {
        return this.packets;
    }

    /**
     * Held keep-alives belong to one connection; sending them on another one gets you kicked for a wrong id.
     */
    public Object getConnection() {
        return this.connection;
    }
}
