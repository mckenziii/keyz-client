package free.minced.crystal;

import free.minced.crystal.event.AttackListener;
import free.minced.crystal.event.BlockBreakingListener;
import free.minced.crystal.event.GameRenderListener;
import free.minced.crystal.event.HudListener;
import free.minced.crystal.event.ItemUseListener;
import free.minced.crystal.event.PacketSendListener;
import free.minced.crystal.event.TickListener;
import free.minced.crystal.setting.CrystalSetting;
import free.minced.events.Event;
import free.minced.events.impl.crystal.EventAttackKey;
import free.minced.events.impl.crystal.EventBlockBreaking;
import free.minced.events.impl.crystal.EventClientTick;
import free.minced.events.impl.crystal.EventItemUse;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.modules.Module;

/**
 * Base for the modules ported from the Respect client. Gives them Respect's module API
 * (settings added with addSettings, listener interfaces) on top of KeYZ's module system.
 * Name and category come from the @ModuleDescriptor annotation like every KeYZ module.
 */
public abstract class CrystalModule extends Module {

    /** Respect modules (un)registered their listeners themselves; KeYZ does that in onEnable/onDisable. */
    protected final ListenerRegistry eventManager = ListenerRegistry.INSTANCE;

    private final CharSequence description;

    protected CrystalModule(CharSequence name, CharSequence description, int key, Category category) {
        super();
        this.description = description;
    }

    public CharSequence getDescription() {
        return description;
    }

    public void addSettings(CrystalSetting... settings) {
        for (CrystalSetting setting : settings) {
            setting.attach(this);
        }
    }

    public void addSetting(CrystalSetting setting) {
        setting.attach(this);
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventClientTick) {
            if (this instanceof TickListener listener) listener.onTick();
        } else if (event instanceof EventItemUse) {
            if (this instanceof ItemUseListener listener) {
                ItemUseListener.ItemUseEvent e = new ItemUseListener.ItemUseEvent();
                listener.onItemUse(e);
                if (e.isCancelled()) event.setCancel(true);
            }
        } else if (event instanceof EventAttackKey) {
            if (this instanceof AttackListener listener) {
                AttackListener.AttackEvent e = new AttackListener.AttackEvent();
                listener.onAttack(e);
                if (e.isCancelled()) event.setCancel(true);
            }
        } else if (event instanceof EventBlockBreaking) {
            if (this instanceof BlockBreakingListener listener) {
                BlockBreakingListener.BlockBreakingEvent e = new BlockBreakingListener.BlockBreakingEvent();
                listener.onBlockBreaking(e);
                if (e.isCancelled()) event.setCancel(true);
            }
        } else if (event instanceof PacketEvent.Send send) {
            if (this instanceof PacketSendListener listener) {
                PacketSendListener.PacketSendEvent e = new PacketSendListener.PacketSendEvent(send.getPacket());
                listener.onPacketSend(e);
                if (e.isCancelled()) event.setCancel(true);
            }
        } else if (event instanceof Render3DEvent render) {
            if (this instanceof GameRenderListener listener) {
                listener.onGameRender(new GameRenderListener.GameRenderEvent(render.getStack(), render.getPartialTicks()));
            }
        } else if (event instanceof Render2DEvent render) {
            if (this instanceof HudListener listener) {
                listener.onRenderHud(new HudListener.HudEvent(render.getContext(), render.getPartialTicks()));
            }
        }
    }

    /** No-op stand-in for Respect's EventManager.add/remove calls inside the ported modules. */
    public static final class ListenerRegistry {
        static final ListenerRegistry INSTANCE = new ListenerRegistry();

        public void add(Class<?> type, Object listener) {
        }

        public void remove(Class<?> type, Object listener) {
        }
    }
}
