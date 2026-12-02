package free.minced.systems;

import free.minced.compat.Compat;


import free.minced.modules.impl.combat.BackTrack;
import free.minced.systems.helpers.IEntityLiving;
import free.minced.Minced;
import free.minced.events.EventCollects;
import free.minced.events.impl.input.binds.InputEvent;
import free.minced.events.impl.player.EventSync;
import free.minced.events.impl.player.PacketEvent;
import free.minced.modules.api.ModuleManager;
import free.minced.modules.impl.misc.UnHook;
import free.minced.systems.draggable.Draggable;
import free.minced.systems.macros.MacrosHandler;
import org.jetbrains.annotations.NotNull;
import free.minced.compat.GLFW;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.HeldItemChangeS2CPacket;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import static free.minced.primary.IHolder.fullNullCheck;
import static free.minced.primary.IHolder.mc;

public class SharedClass {
    public static final ExecutorService executor = Executors.newCachedThreadPool();
    public static int ticksElytraFlying, serverSideSlot;
    public static boolean lockSprint;
    public static boolean serverSprint;
    public static boolean holdMouse;

    private Map<String, Identifier> skinMap = new HashMap<>();

    public static final Identifier ARROW_LOCATION = Compat.id("minced", "textures/arrow.png");
    public static final Identifier LOGO_LOCATION = Compat.id("minced", "textures/logo.png");
    public static final Identifier GLOW_LOCATION = Compat.id("minced", "textures/glow.png");

    public static final Identifier STAR_LOCATION = Compat.id("minced", "textures/star.png");
    public static final Identifier FIRE_FLIES_LOCATION = Compat.id("minced", "textures/glow2.png");

    public static BlockPos GPS_POSITION;

    public static void onMouseKeyReleased(int button) {
        if (mc.currentScreen instanceof ChatScreen) {
            for (Draggable draggable : Minced.getInstance().getDraggableHandler().draggables.values()) { // 0
                draggable.onRelease(button);
            }
        }
        holdMouse = false;
    }

    public static void onMouseKeyPressed(int button) {
        if (button != 0 && !fullNullCheck()) {
            EventCollects.call(new InputEvent(0, button));
        }
        if (mc.currentScreen instanceof ChatScreen) {
            for (Draggable draggable : Minced.getInstance().getDraggableHandler().draggables.values()) { // 1
                draggable.onClick();
            }
        }
        holdMouse = true;
    }

    public static BlockHitResult getEntityHitResult(Entity pShooter, Vec3d pStartVec, Vec3d pEndVec, Box pBoundingBox, Predicate<Entity> pFilter, double pDistance) {
        World level = free.minced.framework.render.WorldCompat.getWorld(pShooter);
        double d0 = pDistance;
        Entity entity = null;
        Vec3d vec3 = null;

        for(Entity entity1 : level.getOtherEntities(pShooter, pBoundingBox, pFilter)) {
            if (Minced.getInstance().getModuleHandler().get(BackTrack.class).isEnabled())
                if (entity1 instanceof IEntityLiving entity52) {
                    for (BackTrack.Position pos : entity52.getBackTrack()) {
                        double margin;
            margin = entity1.getTargetingMargin();
            Box axisalignedbb1 = entity1.getBoundingBox().expand(margin, margin, margin);

                        Vec3d entPos = new Vec3d(entity1.getX(), entity1.getY(), entity1.getZ());
                        Box axisalignedbb = new Box(
                                axisalignedbb1.minX - entPos.x + pos.getPos().x,
                                axisalignedbb1.minY - entPos.y + pos.getPos().y,
                                axisalignedbb1.minZ - entPos.z + pos.getPos().z,
                                axisalignedbb1.maxX - entPos.x + pos.getPos().x,
                                axisalignedbb1.maxY - entPos.y + pos.getPos().y,
                                axisalignedbb1.maxZ - entPos.z + pos.getPos().z
                        );

                        Optional<Vec3d> optional = axisalignedbb.raycast(pStartVec, pEndVec);


                        if (axisalignedbb.contains(pStartVec)) {
                            if (d0 >= 0.0D) {
                                entity = entity1;
                                vec3 = optional.orElse(pStartVec);
                                d0 = 0.0D;
                            }
                        } else if (optional.isPresent()) {
                            Vec3d vector3d1 = optional.get();
                            double d1 = pStartVec.squaredDistanceTo(vector3d1);

                            if (d1 < d0 || d0 == 0.0D) {
                                if (Compat.rootVehicle(entity1) == Compat.rootVehicle(pShooter)) {
                                    if (d0 == 0.0D) {
                                        entity = entity1;
                                        vec3 = vector3d1;
                                    }
                                } else {
                                    entity = entity1;
                                    vec3 = vector3d1;
                                    d0 = d1;
                                }
                            }
                        }
                    }
                }

            double margin2;
            margin2 = entity1.getTargetingMargin();
            Box Box = entity1.getBoundingBox().expand(margin2, margin2, margin2);


            Optional<Vec3d> optional = Box.raycast(pStartVec, pEndVec);


            if (Box.contains(pStartVec)) {
                if (d0 >= 0.0D) {
                    entity = entity1;
                    vec3 = optional.orElse(pStartVec);
                    d0 = 0.0D;
                }
            } else if (optional.isPresent()) {
                Vec3d vec31 = optional.get();
                double d1 = pStartVec.squaredDistanceTo(vec31);
                if (d1 < d0 || d0 == 0.0D) {
                    if (Compat.rootVehicle(entity1) == Compat.rootVehicle(pShooter)) {
                        if (d0 == 0.0D) {
                            entity = entity1;
                            vec3 = vec31;
                        }
                    } else {
                        entity = entity1;
                        vec3 = vec31;
                        d0 = d1;
                    }
                }
            }
        }

        return entity == null ? null : new BlockHitResult(entity, vec3);
    }
    private Identifier getTexture(String n) {
        Identifier id = null;
        if (skinMap.containsKey(n))
            id = skinMap.get(n);

        for (PlayerListEntry ple : mc.getNetworkHandler().getPlayerList())
            if (n.contains(Compat.profileName(ple.getProfile()))) {
                id = Compat.skinTexture(ple);
                if (!skinMap.containsKey(n))
                    skinMap.put(n, id);
                break;
            }

        return id;
    }
    public static void keyPress(int key) {
        // unrecognised keys arrive as -1, which is also the "no key bound" value: they toggled every unbound
        // module (KTLeave gets you kicked, UnHook switches the client off)
        if (key == free.minced.compat.GLFW.GLFW_KEY_UNKNOWN) return;
        if (!fullNullCheck()) {
            EventCollects.call(new InputEvent(1, key));
        }
        if (Minced.getInstance().getModuleHandler().get(UnHook.class).isEnabled() &&
                Minced.getInstance().getModuleHandler().get(UnHook.class).getKey() != key) return;

            if (!Minced.getInstance().getModuleHandler().get(UnHook.class).isEnabled()) {
            if (key == GLFW.GLFW_KEY_RIGHT_SHIFT && MinecraftClient.getInstance() != null) {
                MinecraftClient.getInstance().setScreen(Minced.getInstance().getInterfaceScreen());
            }
        }
        ModuleManager.onKeyPress(key);
        MacrosHandler.onKeyPress(key);

    }

    public static void onSyncWithServer(PacketEvent.@NotNull Send event) {
        if (event.getPacket() instanceof ClientCommandC2SPacket c) {
            if (c.getMode() == ClientCommandC2SPacket.Mode.START_SPRINTING || c.getMode() == ClientCommandC2SPacket.Mode.STOP_SPRINTING) {
                if (lockSprint) {
                    event.setCancel(true);
                    return;
                }

                switch (c.getMode()) {
                    case START_SPRINTING -> serverSprint = true;
                    case STOP_SPRINTING -> serverSprint = false;
                }
            }
        }
        if (event.getPacket() instanceof UpdateSelectedSlotC2SPacket slot) {
            if (serverSideSlot == slot.getSelectedSlot()) {
                event.setCancel(true);
                //ChatHandler.display("Double slot packet!");
            }
            serverSideSlot = slot.getSelectedSlot();
        }
    }

    public static void onPacketReceive(PacketEvent.@NotNull Receive event) {
        if (event.getPacket() instanceof HeldItemChangeS2CPacket slot) {
            serverSideSlot = free.minced.compat.Compat.heldSlot(slot);
        }
    }



    public static void run(Runnable runnable, long delay) {
        executor.execute(() -> {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            runnable.run();
        });
    }

    public static void run(Runnable r) {
        executor.execute(r);
    }

    public static void sleep(int delay) {
        try {
            Thread.sleep(delay);
        } catch (Exception ignored) {
        }
    }

    public static void onEventSync(EventSync event) {
        if (mc.player == null) {
            ticksElytraFlying = 0;
            return;
        }
        if (mc.player.isFallFlying() && Compat.isElytra(Compat.armorSlot(mc.player, 2))) {
            ticksElytraFlying++;
        } else {
            ticksElytraFlying = 0;
        }
    }
}
