package free.minced.modules.impl.combat;

import free.minced.compat.J8;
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
import net.minecraft.entity.player.OtherClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;

@ModuleDescriptor(name = "AntiBot", category = ModuleCategory.COMBAT)

public class AntiBot extends Module {
    private final ModeSetting mode = new ModeSetting("Mode", this, "Beta", "Beta", "Motion", "UUID");


    final Set<UUID> suspectSet = new HashSet<>();
    static final Set<UUID> botSet = new HashSet<>();

    public static final ArrayList<PlayerEntity> bots = new ArrayList<>();
    private final TimerHandler timer = new TimerHandler();
    private int botsNumber = 0;
    private int ticks = 0;

    @Override
    public void onEvent(Event event) {
        if (event instanceof EventSync e) {
            if (mode.is("Motion") || mode.is("UUID")) {
                mc.world.getPlayers().forEach(this::isABot);
                if (AttackAura.target instanceof PlayerEntity ent) isABot(ent);

                bots.forEach(b -> {
                    try {
                        mc.world.removeEntity(b.getId());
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
                // old versions have one player list packet for joins and leaves (its action says which)
                if (packet.getPacket() instanceof PlayerListS2CPacket listPacket) {
                    if (listPacket.getAction() == PlayerListS2CPacket.Action.ADD_PLAYER) {
                        checkPlayerAfterSpawn(listPacket);
                    } else if (listPacket.getAction() == PlayerListS2CPacket.Action.REMOVE_PLAYER) {
                        removePlayerBecauseLeftServer(listPacket);
                    }
                }
            }
        }
        if (event instanceof TickEvent tick) {
            if (mode.is("Beta")) {
                if (!suspectSet.isEmpty()) {
                    mc.world.getPlayers().stream()
                            .filter(player -> suspectSet.contains(player.getUuid()))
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


    private void isABot(PlayerEntity ent) {
        // only other players: Motion mode could flag you (elytra, knockback) and remove your own player from the world
        if (ent == mc.player || !(ent instanceof OtherClientPlayerEntity) || bots.contains(ent))
            return;

        if (mode.is("UUID")) {
            if (!bots.contains(ent) &&
                    !ent.getUuid().equals(UUID.nameUUIDFromBytes(("OfflinePlayer:" + CombatCompat.name(ent)).getBytes(StandardCharsets.UTF_8))) && ent instanceof OtherClientPlayerEntity
                    && !CombatCompat.name(ent).contains("-")) {
                //ChatHandler.display(ent.getName().getString() + "  bot!");
                ++botsNumber;
                bots.add(ent);
            }
        } else if (mode.is("Motion")) {
            double speed = ent.getVelocity().x * ent.getVelocity().x + ent.getVelocity().z * ent.getVelocity().z;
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




    private void checkPlayerAfterSpawn(PlayerListS2CPacket listS2CPacket) {
        listS2CPacket.getEntries().forEach(entry -> {
            GameProfile profile = entry.getProfile();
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

    private void removePlayerBecauseLeftServer(PlayerListS2CPacket removeS2CPacket) {
        removeS2CPacket.getEntries().forEach(entry -> {
            if (entry.getProfile() == null) return;
            UUID uuid = Compat.profileId(entry.getProfile());
            suspectSet.remove(uuid);
            botSet.remove(uuid);
        });
    }

    private boolean isRealPlayer(PlayerListS2CPacket.Entry entry, GameProfile profile) {
        // real players have skin properties in their profile; NPC/bot profiles usually don't
        if (Compat.profileProperties(profile) == null) return false;
        return entry.getLatency() < 2 || !Compat.profileProperties(profile).isEmpty();
    }


    /** Head, chest, legs, feet (empty or null where nothing's worn). */
    private List<ItemStack> getArmorItems(PlayerEntity entity) {
        return J8.listOf(
            Compat.armorSlot(entity, 3),
            Compat.armorSlot(entity, 2),
            Compat.armorSlot(entity, 1),
            Compat.armorSlot(entity, 0)
        );
    }

    private void evaluateSuspectPlayer(PlayerEntity player) {
        Iterable<ItemStack> armor = null;

        if (!isFullyEquipped(player)) {
            armor = getArmorItems(player);
        }
        if ((isFullyEquipped(player) || hasArmorChanged(player, armor))) {
            botSet.add(player.getUuid());
        }
        suspectSet.remove(player.getUuid());
    }

    public boolean isDuplicateProfile(GameProfile profile) {
        return mc.getNetworkHandler().getPlayerList().stream()
                .filter(player -> Compat.profileName(player.getProfile()).equals(Compat.profileName(profile)) && !Compat.profileId(player.getProfile()).equals(Compat.profileId(profile)))
                .count() == 1;
    }

    public boolean isFullyEquipped(PlayerEntity entity) {
        return getArmorItems(entity).stream()
                .allMatch(stack -> !Compat.isEmpty(stack) && free.minced.primary.game.PlayerHandler.getArmorProtection(stack.getItem()) > 0 && !stack.hasEnchantments());
    }

    public boolean hasArmorChanged(PlayerEntity entity, Iterable<ItemStack> prevArmor) {
        if (prevArmor == null) {
            return true;
        }

        List<ItemStack> currentArmorList = getArmorItems(entity);
        List<ItemStack> prevArmorList = StreamSupport.stream(prevArmor.spliterator(), false).collect(java.util.stream.Collectors.toList());

        return !IntStream.range(0, Math.min(currentArmorList.size(), prevArmorList.size()))
                .allMatch(i -> Objects.equals(currentArmorList.get(i), prevArmorList.get(i))) || currentArmorList.size() != prevArmorList.size();
    }

    public static boolean isBot(LivingEntity entity) {
        return Minced.getInstance().getModuleHandler().get(AntiBot.class).mode.is("Beta") ? botSet.contains(entity.getUuid()) : AntiBot.bots.contains(entity);

    }

    public void reset() {
        suspectSet.clear();
        botSet.clear();
    }
}
