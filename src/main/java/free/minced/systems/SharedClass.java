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
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import static free.minced.primary.IHolder.fullNullCheck;
import static free.minced.primary.IHolder.mc;

public class SharedClass {
    public static final ExecutorService executor = Executors.newCachedThreadPool();
    public static int ticksElytraFlying, serverSideSlot;
    public static boolean lockSprint;
    public static boolean serverSprint;
    public static boolean holdMouse;

    private Map<String, Identifier> skinMap = new HashMap<>();

    public static final Identifier ARROW_LOCATION = Identifier.fromNamespaceAndPath("minced", "textures/arrow.png");
    public static final Identifier LOGO_LOCATION = Identifier.fromNamespaceAndPath("minced", "textures/logo.png");
    public static final Identifier GLOW_LOCATION = Identifier.fromNamespaceAndPath("minced", "textures/glow.png");

    public static final Identifier STAR_LOCATION = Identifier.fromNamespaceAndPath("minced", "textures/star.png");
    public static final Identifier FIRE_FLIES_LOCATION = Identifier.fromNamespaceAndPath("minced", "textures/glow2.png");

    public static BlockPos GPS_POSITION;

    public static void onMouseKeyReleased(int button) {
        if (mc.screen instanceof ChatScreen) {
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
        if (mc.screen instanceof ChatScreen) {
            for (Draggable draggable : Minced.getInstance().getDraggableHandler().draggables.values()) { // 1
                draggable.onClick();
            }
        }
        holdMouse = true;
    }

    public static EntityHitResult getEntityHitResult(Entity pShooter, Vec3 pStartVec, Vec3 pEndVec, AABB pBoundingBox, Predicate<Entity> pFilter, double pDistance) {
        Level level = free.minced.framework.render.WorldCompat.getWorld(pShooter);
        double d0 = pDistance;
        Entity entity = null;
        Vec3 vec3 = null;

        for(Entity entity1 : level.getEntities(pShooter, pBoundingBox, pFilter)) {
            if (Minced.getInstance().getModuleHandler().get(BackTrack.class).isEnabled())
                if (entity1 instanceof IEntityLiving entity52) {
                    for (BackTrack.Position pos : entity52.getBackTrack()) {
                        double margin;
            margin = entity1.getPickRadius();
            AABB axisalignedbb1 = entity1.getBoundingBox().inflate(margin);

                        Vec3 entPos = new Vec3(entity1.getX(), entity1.getY(), entity1.getZ());
                        AABB axisalignedbb = new AABB(
                                axisalignedbb1.minX - entPos.x + pos.getPos().x,
                                axisalignedbb1.minY - entPos.y + pos.getPos().y,
                                axisalignedbb1.minZ - entPos.z + pos.getPos().z,
                                axisalignedbb1.maxX - entPos.x + pos.getPos().x,
                                axisalignedbb1.maxY - entPos.y + pos.getPos().y,
                                axisalignedbb1.maxZ - entPos.z + pos.getPos().z
                        );

                        Optional<Vec3> optional = axisalignedbb.clip(pStartVec, pEndVec);


                        if (axisalignedbb.contains(pStartVec)) {
                            if (d0 >= 0.0D) {
                                entity = entity1;
                                vec3 = optional.orElse(pStartVec);
                                d0 = 0.0D;
                            }
                        } else if (optional.isPresent()) {
                            Vec3 vector3d1 = optional.get();
                            double d1 = pStartVec.distanceToSqr(vector3d1);

                            if (d1 < d0 || d0 == 0.0D) {
                                if (entity1.getRootVehicle() == pShooter.getRootVehicle()) {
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
            margin2 = entity1.getPickRadius();
            AABB Box = entity1.getBoundingBox().inflate(margin2);


            Optional<Vec3> optional = Box.clip(pStartVec, pEndVec);


            if (Box.contains(pStartVec)) {
                if (d0 >= 0.0D) {
                    entity = entity1;
                    vec3 = optional.orElse(pStartVec);
                    d0 = 0.0D;
                }
            } else if (optional.isPresent()) {
                Vec3 vec31 = optional.get();
                double d1 = pStartVec.distanceToSqr(vec31);
                if (d1 < d0 || d0 == 0.0D) {
                    if (entity1.getRootVehicle() == pShooter.getRootVehicle()) {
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

        return entity == null ? null : new EntityHitResult(entity, vec3);
    }
    private Identifier getTexture(String n) {
        Identifier id = null;
        if (skinMap.containsKey(n))
            id = skinMap.get(n);

        for (PlayerInfo ple : mc.getConnection().getOnlinePlayers())
            if (n.contains(Compat.profileName(ple.getProfile()))) {
                id = Compat.skinTexture(ple.getSkin());
                if (!skinMap.containsKey(n))
                    skinMap.put(n, id);
                break;
            }

        return id;
    }
    public static void keyPress(int key) {
        // unrecognised keys arrive as -1, which is also the "no key bound" value: they toggled every unbound
        // module (KTLeave gets you kicked, UnHook switches the client off)
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN) return;
        if (!fullNullCheck()) {
            EventCollects.call(new InputEvent(1, key));
        }
        if (Minced.getInstance().getModuleHandler().get(UnHook.class).isEnabled() &&
                Minced.getInstance().getModuleHandler().get(UnHook.class).getKey() != key) return;

            if (!Minced.getInstance().getModuleHandler().get(UnHook.class).isEnabled()) {
            if (key == GLFW.GLFW_KEY_RIGHT_SHIFT && Minecraft.getInstance() != null) {
                Minecraft.getInstance().setScreen(Minced.getInstance().getInterfaceScreen());
            }
        }
        ModuleManager.onKeyPress(key);
        MacrosHandler.onKeyPress(key);

    }

    public static void onSyncWithServer(PacketEvent.@NotNull Send event) {
        if (event.getPacket() instanceof ServerboundPlayerCommandPacket c) {
            if (c.getAction() == ServerboundPlayerCommandPacket.Action.START_SPRINTING || c.getAction() == ServerboundPlayerCommandPacket.Action.STOP_SPRINTING) {
                if (lockSprint) {
                    event.setCancel(true);
                    return;
                }

                switch (c.getAction()) {
                    case START_SPRINTING -> serverSprint = true;
                    case STOP_SPRINTING -> serverSprint = false;
                }
            }
        }
        if (event.getPacket() instanceof ServerboundSetCarriedItemPacket slot) {
            if (serverSideSlot == slot.getSlot()) {
                event.setCancel(true);
                //ChatHandler.display("Double slot packet!");
            }
            serverSideSlot = slot.getSlot();
        }
    }

    public static void onPacketReceive(PacketEvent.@NotNull Receive event) {
        if (event.getPacket() instanceof ClientboundSetHeldSlotPacket slot) {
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
        if (mc.player.isFallFlying() && mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
            ticksElytraFlying++;
        } else {
            ticksElytraFlying = 0;
        }
    }
}
