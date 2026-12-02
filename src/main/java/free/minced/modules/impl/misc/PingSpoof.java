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
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import lombok.Getter;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import java.util.HashSet;

@Getter
@ModuleDescriptor(name = "PingSpoof", category = ModuleCategory.MISC)
public class PingSpoof extends Module {

    public final NumberSetting ping = new NumberSetting("Ping",this,500f,1f,1500f,1f);
    public final BooleanSetting scaffoldOnly = new BooleanSetting("Scaffold only", this, false);
    private final Object2LongMap<ServerboundKeepAlivePacket> packets = new Object2LongOpenHashMap<>();

    /** Held keep-alives belong to one connection; sending them on another one gets you kicked for a wrong id. */
    private Object connection;

    @Override
    public void onEvent(Event e) {
        Object current = mc.getConnection() == null ? null : mc.getConnection().getConnection();
        if (current != connection) {
            packets.clear();
            connection = current;
        }
        if (e instanceof PacketEvent.Send event) {
            // "Scaffold only" limits holding new keep-alives, never sending held ones (the server kicks after 15 s)
            if (scaffoldOnly.isEnabled() && !Minced.getInstance().getModuleHandler().get(Scaffold.class).isEnabled()) return;
            if (mc.player == null || mc.level == null) return;

            if (event.getPacket() instanceof ServerboundKeepAlivePacket packet) {
                if (!this.packets.isEmpty() && new HashSet<>(this.packets.keySet()).contains(packet)) {
                    this.packets.removeLong(packet);
                    return;
                }

                this.packets.put(packet, System.currentTimeMillis());

                event.setCancel(true);
            }
        }

        if (e instanceof PacketEvent.Receive event) {
            if (mc.player == null || mc.level == null) return;

            for (ServerboundKeepAlivePacket packet : new HashSet<>(this.packets.keySet())) {
                if (this.packets.getLong(packet) + ping.getValue().longValue() <= System.currentTimeMillis()) {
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
        if (mc.getConnection() != null && mc.getConnection().getConnection() == connection) {
            for (ServerboundKeepAlivePacket packet : new HashSet<>(this.packets.keySet())) {
                free.minced.primary.IHolder.sendPacket(packet);
            }
        }
        this.packets.clear();
    }
}
