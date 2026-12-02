package free.minced.modules.impl.misc;

import free.minced.compat.Compat;

import free.minced.Minced;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.framework.font.Fonts;
import free.minced.events.Event;
import free.minced.events.impl.mobility.EventMove;
import free.minced.events.impl.player.EventSync;
import free.minced.events.impl.player.PacketEvent;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.IHolder;
import free.minced.primary.game.MobilityHandler;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.NumberSetting;
import free.minced.compat.GLFW;

import java.awt.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.world.World;

import static free.minced.primary.other.KeyHandler.isKeyPressed;

/**
 * Moves the camera away from you. Old Minecraft draws the world from the camera entity (there's no separate Camera
 * object to move), so while this is on the camera entity is a {@link CameraEntity}, an invisible entity kept at the
 * fake position. The hooks that keep the rest of the game on you are in free.minced.mixin.misc: you still walk and
 * send your movement (ClientPlayerEntity.isCamera), the crosshair still aims from you (updateTargetedEntity), the HUD
 * still shows your hotbar and health (InGameHud.render), and your hand isn't drawn at the camera (renderHand).
 */
@ModuleDescriptor(name = "FreeCam", category = ModuleCategory.MISC)
public class FreeCam extends Module {
    private final NumberSetting speed = new NumberSetting("Horizontal Speed", this, 1f, 0.1f, 3f, 0.1f);

    private final NumberSetting hspeed = new NumberSetting("Vertical Speed", this, 0.42f, 0.1f, 3f, 0.1f);
    private final BooleanSetting freeze = new BooleanSetting("Freeze", this, false);
    private float fakeYaw, fakePitch, prevFakeYaw, prevFakePitch, YFORVCLIP;
    private double fakeX, fakeY, fakeZ, prevFakeX, prevFakeY, prevFakeZ;
    public LivingEntity trackEntity;
    /** What the world is drawn from while this is on (null while off). */
    private CameraEntity camera;

    @Override
    public void onEvent(Event e) {
        if (e instanceof EventSync event) {
            prevFakeYaw = fakeYaw;
            prevFakePitch = fakePitch;

            if (isKeyPressed(GLFW.GLFW_KEY_ESCAPE) || isKeyPressed(GLFW.GLFW_KEY_LEFT_SHIFT) || isKeyPressed(GLFW.GLFW_KEY_RIGHT_SHIFT))
                trackEntity = null;

            if (trackEntity != null) {
                fakeYaw = trackEntity.getYaw();
                fakePitch = trackEntity.getPitch();

                prevFakeX = fakeX;
                prevFakeY = fakeY;
                prevFakeZ = fakeZ;

                fakeX = trackEntity.getX();
                fakeY = trackEntity.getY() + trackEntity.getEyeHeight();
                fakeZ = trackEntity.getZ();
            } else {
                fakeYaw = mc.player.getYaw();
                fakePitch = mc.player.getPitch();
            }

            if (trackEntity == null) {
                double[] motion = MobilityHandler.forward(speed.getValue().floatValue());

                prevFakeX = fakeX;
                prevFakeY = fakeY;
                prevFakeZ = fakeZ;

                fakeX += motion[0];
                fakeZ += motion[1];

                if (mc.options.jumpKey.isPressed())
                    fakeY += hspeed.getValue().floatValue();

                if (mc.options.sneakKey.isPressed())
                    fakeY -= hspeed.getValue().floatValue();
            }

            updateCamera();
        }
        if (e instanceof Render2DEvent event) {
            String y = String.valueOf((int) (fakeY - YFORVCLIP));
            Fonts.SEMI_12.drawString(event.getStack(), y, mc.getWindow().getScaledWidth() / 2f + 10F,
                    mc.getWindow().getScaledHeight() / 2f - 1.5f, Color.WHITE);

        }
        if (e instanceof EventMove eventMove) {
            if (freeze.isEnabled()) {
                eventMove.setX(0.);
                eventMove.setY(0.);
                eventMove.setZ(0.);
                eventMove.setCancel(true);
            }
        }
        if (e instanceof PacketEvent.Send event) {
            if (freeze.isEnabled() && event.getPacket() instanceof PlayerMoveC2SPacket)
                e.setCancel(true);
        }
    }

    @Override
    public void onEnable() {
        mc.chunkCullingEnabled = false;
        trackEntity = null;

        YFORVCLIP = (float) mc.player.getY();

        fakePitch = mc.player.getPitch();
        fakeYaw = mc.player.getYaw();

        prevFakePitch = fakePitch;
        prevFakeYaw = fakeYaw;

        fakeX = mc.player.getX();
        fakeY = mc.player.getY() + mc.player.getEyeHeight();
        fakeZ = mc.player.getZ();

        prevFakeX = mc.player.getX();
        prevFakeY = mc.player.getY();
        prevFakeZ = mc.player.getZ();
        super.onEnable();
        // UnHook keeps modules from running: then the camera stays on you
        if (!Minced.getInstance().getModuleHandler().get(UnHook.class).isEnabled()) updateCamera();
    }

    @Override
    public void onDisable() {
        // back to your own view (also when this goes off without a world)
        if (camera != null && mc.getCameraEntity() == camera && mc.player != null) mc.setCameraEntity(mc.player);
        camera = null;
        if (IHolder.fullNullCheck()) return;
        mc.chunkCullingEnabled = true;
        super.onDisable();
    }

    /**
     * Puts the camera entity where the fake camera is this tick (each frame the game draws from between its last and
     * current position and rotation, as getFakeX() etc. interpolate), and makes it the camera again if the game
     * switched back to you (it does when you respawn or change worlds).
     */
    private void updateCamera() {
        if (mc.player == null || mc.world == null) return;
        if (camera == null || camera.world != mc.world) camera = new CameraEntity(mc.world);
        camera.updatePosition(fakeX, fakeY, fakeZ);
        camera.prevX = camera.prevTickX = prevFakeX;
        camera.prevY = camera.prevTickY = prevFakeY;
        camera.prevZ = camera.prevTickZ = prevFakeZ;
        camera.prevYaw = prevFakeYaw;
        camera.yaw = fakeYaw;
        camera.prevPitch = prevFakePitch;
        camera.pitch = fakePitch;
        // the chunk the camera is in (the world keeps this up to date only for entities in it); the world renderer
        // rebuilds its chunk grid around the camera when it changes
        camera.chunkX = net.minecraft.util.math.MathHelper.floor(fakeX) >> 4;
        camera.chunkY = net.minecraft.util.math.MathHelper.floor(fakeY) >> 4;
        camera.chunkZ = net.minecraft.util.math.MathHelper.floor(fakeZ) >> 4;
        if (mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
    }

    /** The camera entity while FreeCam is on and the world is drawn from it, else null (for the misc mixins). */
    public Entity getCamera() {
        return isEnabled() && camera != null && mc.getCameraEntity() == camera ? camera : null;
    }

    public float getFakeYaw() {
        return (float) DrawHandler.interpolate(prevFakeYaw, fakeYaw, Compat.partialTick(false));
    }

    public float getFakePitch() {
        return (float) DrawHandler.interpolate(prevFakePitch, fakePitch, Compat.partialTick(false));
    }

    public double getFakeX() {
        return DrawHandler.interpolate(prevFakeX, fakeX, Compat.partialTick(false));
    }

    public double getFakeY() {
        return DrawHandler.interpolate(prevFakeY, fakeY, Compat.partialTick(false));
    }

    public double getFakeZ() {
        return DrawHandler.interpolate(prevFakeZ, fakeZ, Compat.partialTick(false));
    }

    /**
     * The fake camera: never added to the world, never drawn, no collision. Its eye height is 0, so the camera sits
     * at its position (the fake position already includes your eye height).
     */
    public static final class CameraEntity extends Entity {
        CameraEntity(World world) {
            super(world);
            this.noClip = true;
            this.setBounds(0.0F, 0.0F);
        }

        @Override
        protected void initDataTracker() {
        }

        @Override
        protected void readCustomDataFromNbt(NbtCompound nbt) {
        }

        @Override
        protected void writeCustomDataToNbt(NbtCompound nbt) {
        }

        @Override
        public float getEyeHeight() {
            return 0.0F;
        }

        @Override
        public boolean collides() {
            return false;
        }

        @Override
        public boolean shouldRender(double distance) {
            return false;
        }
    }
}
