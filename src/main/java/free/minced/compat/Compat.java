package free.minced.compat;

//? if >=1.21.6 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
//?}
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
//? if >=1.21.9 {
import net.minecraft.world.entity.player.PlayerSkin;
//?} else
/*import net.minecraft.client.resources.PlayerSkin;*/
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.joml.Vector4fc;

/**
 * Game calls that differ between Minecraft versions, kept in one place so the rest of KeYZ calls these helpers and
 * reads the same on every version. The //? blocks are switched by Stonecutter for the version being built (see
 * stonecutter.gradle.kts); the code in git is the 1.21.11 form.
 */
public final class Compat {
    private Compat() {
    }

    // ---------------------------------------------------------------- camera

    public static float pitch(Camera camera) {
        //? if >=1.21.11 {
        return camera.xRot();
        //?} else
        /*return camera.getXRot();*/
    }

    public static float yaw(Camera camera) {
        //? if >=1.21.11 {
        return camera.yRot();
        //?} else
        /*return camera.getYRot();*/
    }

    public static BlockPos blockPos(Camera camera) {
        //? if >=1.21.11 {
        return camera.blockPosition();
        //?} else
        /*return camera.getBlockPosition();*/
    }

    // ---------------------------------------------------------------- rendering

    /** Per-vertex line width (1.21.11+); before that lines use the pipeline's width, so this does nothing. */
    public static VertexConsumer lineWidth(VertexConsumer vertex, float width) {
        //? if >=1.21.11 {
        return vertex.setLineWidth(width);
        //?} else
        /*return vertex;*/
    }

    // GPU device helpers for the 1.21.6+ render pipelines (before 1.21.6 they draw through GlShaderDraw)
    //? if >=1.21.6 {
    /** A GPU buffer (the size is a long from 1.21.11, an int before). */
    public static GpuBuffer createBuffer(Supplier<String> label, int usage, long size) {
        //? if >=1.21.11 {
        return RenderSystem.getDevice().createBuffer(label, usage, size);
        //?} else
        /*return RenderSystem.getDevice().createBuffer(label, usage, (int) size);*/
    }

    //?}

    /** The OpenGL id of a game texture, or 0 if it has none (yet). From 1.21.5 textures sit behind GpuTexture. */
    public static int glTextureId(net.minecraft.client.renderer.texture.AbstractTexture texture) {
        if (texture == null) return 0;
        try {
            //? if >=1.21.5 {
            return texture.getTexture() instanceof com.mojang.blaze3d.opengl.GlTexture gl ? gl.glId() : 0;
            //?} else
            /*return texture.getId();*/
        } catch (RuntimeException notUploadedYet) {
            return 0;
        }
    }

    //? if >=1.21.6 {
    /** The per-draw transform uniforms (before 1.21.11 they also carried a line width). */
    public static GpuBufferSlice writeTransform(Matrix4fc modelView, Vector4fc colorModulator, Vector3fc modelOffset, Matrix4fc textureMatrix) {
        //? if >=1.21.11 {
        return RenderSystem.getDynamicUniforms().writeTransform(modelView, colorModulator, modelOffset, textureMatrix);
        //?} else
        /*return RenderSystem.getDynamicUniforms().writeTransform(modelView, colorModulator, modelOffset, textureMatrix, 1.0F);*/
    }
    //?}

    // ---------------------------------------------------------------- players and accounts

    // GameProfile is a record (name(), id(), properties()) from 1.21.9's authlib 7; before, getName() etc.

    public static String profileName(GameProfile profile) {
        //? if >=1.21.9 {
        return profile.name();
        //?} else
        /*return profile.getName();*/
    }

    public static UUID profileId(GameProfile profile) {
        //? if >=1.21.9 {
        return profile.id();
        //?} else
        /*return profile.getId();*/
    }

    public static PropertyMap profileProperties(GameProfile profile) {
        //? if >=1.21.9 {
        return profile.properties();
        //?} else
        /*return profile.getProperties();*/
    }

    /** A player's skin texture. */
    public static Identifier skinTexture(PlayerSkin skin) {
        //? if >=1.21.9 {
        return skin.body().texturePath();
        //?} else
        /*return skin.texture();*/
    }

    /** An offline account (the alt manager), "0" as its token. */
    public static User offlineUser(String name, UUID id) {
        //? if >=1.21.9 {
        return new User(name, id, "0", Optional.of(""), Optional.of(""));
        //?} else
        /*return new User(name, id, "0", Optional.of(""), Optional.of(""), User.Type.LEGACY);*/
    }

    public static MinecraftSessionService sessionService() {
        //? if >=1.21.9 {
        return Minecraft.getInstance().services().sessionService();
        //?} else
        /*return Minecraft.getInstance().getMinecraftSessionService();*/
    }

    // ---------------------------------------------------------------- window and keys

    /** The game window's GLFW handle. */
    public static long window() {
        //? if >=1.21.9 {
        return Minecraft.getInstance().getWindow().handle();
        //?} else
        /*return Minecraft.getInstance().getWindow().getWindow();*/
    }

    /** Whether a keyboard key is held. */
    public static boolean isKeyDown(int key) {
        //? if >=1.21.9 {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
        //?} else
        /*return InputConstants.isKeyDown(window(), key);*/
    }

    // ---------------------------------------------------------------- inventory

    /** The selected hotbar slot (a public field before 1.21.5). */
    public static int selectedSlot(net.minecraft.world.entity.player.Inventory inventory) {
        //? if >=1.21.5 {
        return inventory.getSelectedSlot();
        //?} else
        /*return inventory.selected;*/
    }

    public static void setSelectedSlot(net.minecraft.world.entity.player.Inventory inventory, int slot) {
        //? if >=1.21.5 {
        inventory.setSelectedSlot(slot);
        //?} else
        /*inventory.selected = slot;*/
    }

    /** The hotbar slot a server's "set held slot" packet selects (a record from 1.21.4). */
    public static int heldSlot(net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket packet) {
        //? if >=1.21.4 {
        return packet.slot();
        //?} else
        /*return packet.getSlot();*/
    }

    // ---------------------------------------------------------------- packets

    // movement packets carry a horizontal-collision flag from 1.21.2 (ignored before)

    public static net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos movePos(double x, double y, double z, boolean onGround, boolean horizontalCollision) {
        //? if >=1.21.2 {
        return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(x, y, z, onGround, horizontalCollision);
        //?} else
        /*return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(x, y, z, onGround);*/
    }

    public static net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot movePosRot(double x, double y, double z, float yaw, float pitch, boolean onGround, boolean horizontalCollision) {
        //? if >=1.21.2 {
        return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot(x, y, z, yaw, pitch, onGround, horizontalCollision);
        //?} else
        /*return new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot(x, y, z, yaw, pitch, onGround);*/
    }

    // ---------------------------------------------------------------- items and world

    // item cooldowns are per stack (cooldown groups) from 1.21.2, per item before

    public static boolean onCooldown(net.minecraft.world.item.ItemCooldowns cooldowns, net.minecraft.world.item.ItemStack stack) {
        //? if >=1.21.2 {
        return cooldowns.isOnCooldown(stack);
        //?} else
        /*return cooldowns.isOnCooldown(stack.getItem());*/
    }

    public static void addCooldown(net.minecraft.world.item.ItemCooldowns cooldowns, net.minecraft.world.item.ItemStack stack, int ticks) {
        //? if >=1.21.2 {
        cooldowns.addCooldown(stack, ticks);
        //?} else
        /*cooldowns.addCooldown(stack.getItem(), ticks);*/
    }

    /** The lowest block height of a world. */
    public static int minY(net.minecraft.world.level.Level level) {
        //? if >=1.21.2 {
        return level.getMinY();
        //?} else
        /*return level.getMinBuildHeight();*/
    }

    // ---------------------------------------------------------------- textures and text

    /** A texture made from an image (named for debugging from 1.21.5). */
    public static net.minecraft.client.renderer.texture.DynamicTexture dynamicTexture(String name, com.mojang.blaze3d.platform.NativeImage image) {
        //? if >=1.21.5 {
        return new net.minecraft.client.renderer.texture.DynamicTexture(() -> name, image);
        //?} else
        /*return new net.minecraft.client.renderer.texture.DynamicTexture(image);*/
    }

    /** A hover event showing text (HoverEvent became a set of records in 1.21.5). */
    public static net.minecraft.network.chat.HoverEvent showText(net.minecraft.network.chat.Component text) {
        //? if >=1.21.5 {
        return new net.minecraft.network.chat.HoverEvent.ShowText(text);
        //?} else
        /*return new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, text);*/
    }

    // ---------------------------------------------------------------- game

    /** The running Minecraft version's name, e.g. "1.21.5". */
    public static String minecraftVersion() {
        //? if >=1.21.6 {
        return net.minecraft.SharedConstants.getCurrentVersion().name();
        //?} else
        /*return net.minecraft.SharedConstants.getCurrentVersion().getName();*/
    }

    // ---------------------------------------------------------------- registries

    /** A registry key's id as text, e.g. "minecraft:sharpness". */
    public static String keyId(ResourceKey<?> key) {
        //? if >=1.21.11 {
        return key.identifier().toString();
        //?} else
        /*return key.location().toString();*/
    }
}
