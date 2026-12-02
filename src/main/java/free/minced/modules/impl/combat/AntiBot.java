package free.minced.modules.impl.combat;

import free.minced.compat.Compat;


import com.mojang.authlib.GameProfile;
import free.minced.Minced;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.TickEvent;
import free.minced.events.Event;
import free.minced.events.impl.player.EventSync;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.time.TimerHandler;
import free.minced.systems.setting.impl.ModeSetting;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@ModuleDescriptor(name = "AntiBot", category = ModuleCategory.COMBAT)

public class AntiBot extends Module {
    private final ModeSetting mode = new ModeSetting("Mode", this, "Beta", "Beta", "Motion", "UUID");


    final Set<UUID> suspectSet = new HashSet<>();
    static final Set<UUID> botSet = new HashSet<>();

    public static final ArrayList<Player> bots = new ArrayList<>();
    private final TimerHandler timer = new TimerHandler();
    private int botsNumber = 0;
    private int ticks = 0;

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventSync e) {
            if (mode.is("Motion") || mode.is("UUID")) {
                mc.level.players().forEach(this::isABot);
                if (AttackAura.target instanceof Player ent) isABot(ent);

                bots.forEach(b -> {
                    try {
                        mc.level.removeEntity(b.getId(), Entity.RemovalReason.KILLED);
                    } catch (Exception ignored) {
                    }
                });

                if (timer.passedMs(10000)) {
                    bots.clear();
                    botsNumber = 0;
                    ticks = 0;
                    timer.reset();
                }
            }
        }

        if (event instanceof PacketEvent packet) {
            if (mode.is("Beta")) {
                if (packet.getPacket() instanceof ClientboundPlayerInfoUpdatePacket listPacket) {
                    checkPlayerAfterSpawn(listPacket);
                } else if (packet.getPacket() instanceof ClientboundPlayerInfoRemovePacket removePacket) {
                    removePlayerBecauseLeftServer(removePacket);
                }
            }
        }
        if (event instanceof TickEvent tick) {
            if (mode.is("Beta")) {
                if (!suspectSet.isEmpty()) {
                    mc.level.players().stream()
                            .filter(player -> suspectSet.contains(player.getUUID()))
                            .forEach(this::evaluateSuspectPlayer);
                }
            }
        }
    }
    @Override
    public void onDisable() {
        reset();
        bots.clear();
        botsNumber = 0;
        ticks = 0;
        timer.reset();
        super.onDisable(); // was missing, so AntiBot kept running (and removing players) while shown as off
    }


    private void isABot(Player ent) {
        // only other players: Motion mode could flag you (elytra, knockback) and remove your own player from the world
        if (ent == mc.player || !(ent instanceof RemotePlayer) || bots.contains(ent))
            return;

        if (mode.is("UUID")) {
            if (!bots.contains(ent) &&
                    !ent.getUUID().equals(UUID.nameUUIDFromBytes(("OfflinePlayer:" + ent.getName().getString()).getBytes(StandardCharsets.UTF_8))) && ent instanceof RemotePlayer
                    && !ent.getName().getString().contains("-")) {
                //ChatHandler.display(ent.getName().getString() + "  bot!");
                ++botsNumber;
                bots.add(ent);
            }
        } else if (mode.is("Motion")) {
            double speed = ent.getDeltaMovement().x * ent.getDeltaMovement().x + ent.getDeltaMovement().z * ent.getDeltaMovement().z;
            if (speed > 0.5 && !bots.contains(ent)) {
                if (ticks >= 3) {
                    //ChatHandler.display(ent.getName().getString() + "  bot!");
                    ++botsNumber;
                    bots.add(ent);
                }
                ticks++;
            }
        }
    }




    private void checkPlayerAfterSpawn(ClientboundPlayerInfoUpdatePacket listS2CPacket) {
        listS2CPacket.newEntries().forEach(entry -> {
            GameProfile profile = entry.profile();
            if (profile == null || isRealPlayer(entry, profile)) {
                return;
            }

            if (isDuplicateProfile(profile)) {
                botSet.add(Compat.profileId(profile));
            } else {
                suspectSet.add(Compat.profileId(profile));
            }
        });
    }

    private void removePlayerBecauseLeftServer(ClientboundPlayerInfoRemovePacket removeS2CPacket) {
        removeS2CPacket.profileIds().forEach(uuid -> {
            suspectSet.remove(uuid);
            botSet.remove(uuid);
        });
    }

    private boolean isRealPlayer(ClientboundPlayerInfoUpdatePacket.Entry entry, GameProfile profile) {
        // real players have skin properties in their profile; NPC/bot profiles usually don't
        if (Compat.profileProperties(profile) == null) return false;
        return entry.latency() < 2 || !Compat.profileProperties(profile).isEmpty();
    }


    private List<ItemStack> getArmorItems(Player entity) {
        return List.of(
            entity.getItemBySlot(EquipmentSlot.HEAD),
            entity.getItemBySlot(EquipmentSlot.CHEST),
            entity.getItemBySlot(EquipmentSlot.LEGS),
            entity.getItemBySlot(EquipmentSlot.FEET)
        );
    }

    private void evaluateSuspectPlayer(Player player) {
        Iterable<ItemStack> armor = null;

        if (!isFullyEquipped(player)) {
            armor = getArmorItems(player);
        }
        if ((isFullyEquipped(player) || hasArmorChanged(player, armor))) {
            botSet.add(player.getUUID());
        }
        suspectSet.remove(player.getUUID());
    }

    public boolean isDuplicateProfile(GameProfile profile) {
        return mc.getConnection().getOnlinePlayers().stream()
                .filter(player -> Compat.profileName(player.getProfile()).equals(Compat.profileName(profile)) && !Compat.profileId(player.getProfile()).equals(Compat.profileId(profile)))
                .count() == 1;
    }

    public boolean isFullyEquipped(Player entity) {
        return getArmorItems(entity).stream()
                .allMatch(stack -> free.minced.primary.game.PlayerHandler.getArmorProtection(stack.getItem()) > 0 && !stack.isEnchanted());
    }

    public boolean hasArmorChanged(Player entity, Iterable<ItemStack> prevArmor) {
        if (prevArmor == null) {
            return true;
        }

        List<ItemStack> currentArmorList = getArmorItems(entity);
        List<ItemStack> prevArmorList = StreamSupport.stream(prevArmor.spliterator(), false).toList();

        return !IntStream.range(0, Math.min(currentArmorList.size(), prevArmorList.size()))
                .allMatch(i -> currentArmorList.get(i).equals(prevArmorList.get(i))) || currentArmorList.size() != prevArmorList.size();
    }

    public static boolean isBot(LivingEntity entity) {
        return Minced.getInstance().getModuleHandler().get(AntiBot.class).mode.is("Beta") ? botSet.contains(entity.getUUID()) : AntiBot.bots.contains(entity);

    }

    public void reset() {
        suspectSet.clear();
        botSet.clear();
    }
}
