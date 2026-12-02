package free.minced.compat;

//? if >=1.21.6 <26.1 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
//?}
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.authlib.GameProfile;
//? if >=26.3 {
/*import com.mojang.authlib.minecraft.SessionService;
*///?} else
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
//?} else if >=1.20.2 {
/*import net.minecraft.client.resources.PlayerSkin;
*///?}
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
    //? if >=1.21.6 <26.1 {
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

    //? if >=1.21.6 <26.1 {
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

    /** A player's skin texture (PlayerSkin from 1.20.2, a plain location before). */
    public static Identifier skinTexture(net.minecraft.client.multiplayer.PlayerInfo info) {
        //? if >=1.20.2 {
        return skinTexture(info.getSkin());
        //?} else
        /*return info.getSkinLocation();*/
    }

    public static Identifier skinTexture(net.minecraft.client.player.AbstractClientPlayer player) {
        //? if >=1.20.2 {
        return skinTexture(player.getSkin());
        //?} else
        /*return player.getSkinTextureLocation();*/
    }

    //? if >=1.20.2 {
    private static Identifier skinTexture(PlayerSkin skin) {
        //? if >=1.21.9 {
        return skin.body().texturePath();
        //?} else
        /*return skin.texture();*/
    }
    //?}

    /** An offline account (the alt manager), "0" as its token. */
    public static User offlineUser(String name, UUID id) {
        //? if >=1.21.9 {
        return new User(name, id, "0", Optional.of(""), Optional.of(""));
        //?} else if >=1.20.2 {
        /*return new User(name, id, "0", Optional.of(""), Optional.of(""), User.Type.LEGACY);
        *///?} else
        /*return new User(name, id.toString().replace("-", ""), "0", Optional.of(""), Optional.of(""), User.Type.LEGACY);*/
    }

    /** Your account's skin "textures" property signed by Mojang, as {value, signature} (for global chat sign-in). */
    public static String[] signedTextures(UUID id) {
        //? if >=1.20.2 {
        var result = sessionService().fetchProfile(id, true);
        if (result == null) throw new IllegalStateException("couldn't fetch your signed profile");
        GameProfile profile = result.profile();
        //?} else
        /*GameProfile profile = sessionService().fillProfileProperties(new GameProfile(id, null), true);*/
        for (com.mojang.authlib.properties.Property property : profileProperties(profile).get("textures")) {
            //? if >=1.20.2 {
            if (property.signature() != null) return new String[]{property.value(), property.signature()};
            //?} else
            /*if (property.getSignature() != null) return new String[]{property.getValue(), property.getSignature()};*/
        }
        throw new IllegalStateException("profile has no Mojang signature");
    }

    /** Your own account's profile. */
    public static GameProfile gameProfile() {
        //? if >=1.20.2 {
        return Minecraft.getInstance().getGameProfile();
        //?} else
        /*return Minecraft.getInstance().getUser().getGameProfile();*/
    }

    /** Whether the F3 debug screen is open. */
    public static boolean debugScreenShown() {
        //? if >=1.20.2 {
        return Minecraft.getInstance().getDebugOverlay().showDebugScreen();
        //?} else
        /*return Minecraft.getInstance().options.renderDebug;*/
    }

    // (authlib 10, from 26.3, calls it SessionService)
    //? if >=26.3 {
    /*public static SessionService sessionService() {
    *///?} else
    public static MinecraftSessionService sessionService() {
        //? if >=1.21.9 {
        return Minecraft.getInstance().services().sessionService();
        //?} else
        /*return Minecraft.getInstance().getMinecraftSessionService();*/
    }

    // ---------------------------------------------------------------- window and keys

    //? if >=1.21.9 {
    /** The modifier keys held with a typed character (26.1 dropped them from the event; 0 then). */
    public static int modifiers(net.minecraft.client.input.CharacterEvent event) {
        //? if >=26.1 {
        /*return 0;
        *///?} else
        return event.modifiers();
    }
    //?}

    /** Minecraft's options screen opened from {@code parent} (from 26.1 it also asks whether it's opened in game). */
    public static net.minecraft.client.gui.screens.Screen optionsScreen(net.minecraft.client.gui.screens.Screen parent) {
        //? if >=26.1 <26.3 {
        /*return new net.minecraft.client.gui.screens.options.OptionsScreen(parent, Minecraft.getInstance().options, false);
        *///?} else if >=1.21 {
        return new net.minecraft.client.gui.screens.options.OptionsScreen(parent, Minecraft.getInstance().options);
        //?} else
        /*return new net.minecraft.client.gui.screens.OptionsScreen(parent, Minecraft.getInstance().options);*/
    }

    /** Shows a line in your chat (only you see it). */
    public static void showChat(net.minecraft.world.entity.player.Player player, net.minecraft.network.chat.Component text) {
        //? if >=26.1 {
        /*player.sendSystemMessage(text);
        *///?} else
        player.displayClientMessage(text, false);
    }

    /** The game window's GLFW handle. */
    public static long window() {
        //? if >=1.21.9 {
        return Minecraft.getInstance().getWindow().handle();
        //?} else
        /*return Minecraft.getInstance().getWindow().getWindow();*/
    }

    /** Whether a keyboard key (a GLFW key code, see {@link Keys}) is held. */
    public static boolean isKeyDown(int key) {
        return Keys.isKeyDown(key);
    }

    /** Whether a key is held, by Minecraft's own key code (an SDL scancode from 26.3). */
    public static boolean isGameKeyDown(int key) {
        //? if >=26.3 {
        /*return InputConstants.isKeyDown(key);
        *///?} else if >=1.21.9 {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
        //?} else
        /*return InputConstants.isKeyDown(window(), key);*/
    }

    //? if >=1.21.9 {
    /** A key event's scancode (26.3's SDL events carry the scancode as the key itself). */
    public static int scancode(net.minecraft.client.input.KeyEvent event) {
        //? if >=26.3 {
        /*return event.key();
        *///?} else
        return event.scancode();
    }
    //?}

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

    /** Whether a sent packet attacks an entity (its own packet from 26.1, an interact packet's "attack" action before). */
    public static boolean isAttackPacket(net.minecraft.network.protocol.Packet<?> packet) {
        //? if >=26.1 {
        /*return packet instanceof net.minecraft.network.protocol.game.ServerboundAttackPacket;
        *///?} else
        return packet instanceof net.minecraft.network.protocol.game.ServerboundInteractPacket interact && free.minced.primary.game.PlayerHandler.getInteractType(interact) == free.minced.primary.game.PlayerHandler.InteractType.ATTACK;
    }

    /** The entity a "set motion" (knockback) packet is for (a record from 26.1). */
    public static int motionEntityId(net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket packet) {
        //? if >=26.1 {
        /*return packet.id();
        *///?} else
        return packet.getId();
    }

    /** The legacy (§) colour code of a text colour, or null if it isn't one of the 16 (26.2 dropped ChatFormatting.getByName). */
    public static net.minecraft.ChatFormatting legacyColor(net.minecraft.network.chat.TextColor color) {
        //? if >=26.2 {
        /*for (net.minecraft.ChatFormatting format : net.minecraft.ChatFormatting.values()) {
            net.minecraft.network.chat.TextColor legacy;
            try {
                legacy = net.minecraft.network.chat.TextColor.fromLegacyFormat(format);
            } catch (RuntimeException notAColor) {
                continue;
            }
            if (legacy != null && legacy.getValue() == color.getValue()) return format;
        }
        return null;
        *///?} else {
        net.minecraft.ChatFormatting format = net.minecraft.ChatFormatting.getByName(color.serialize());
        return format != null && format.isColor() ? format : null;
        //?}
    }

    /**
     * Swings an arm, which for you also tells the server (a swing packet; from 26.3 the swing needs an animation
     * and the server is told with a "punch" when the swing starts, like vanilla does).
     */
    public static void swing(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.InteractionHand hand) {
        //? if >=26.3 {
        /*boolean started = entity.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        var connection = Minecraft.getInstance().getConnection();
        if (started && entity == Minecraft.getInstance().player && connection != null) {
            connection.send(net.minecraft.network.protocol.game.ServerboundPunchPacket.INSTANCE);
        }
        *///?} else
        entity.swing(hand);
    }

    /** Opens a web link in the system browser (26.3 moved this from Util's platform to Blaze3D). */
    public static void openUri(java.net.URI uri) {
        //? if >=26.3 {
        /*com.mojang.blaze3d.Blaze3D.openUri(uri);
        *///?} else if >=1.21.11 {
        net.minecraft.util.Util.getPlatform().openUri(uri);
        //?} else
        /*net.minecraft.Util.getPlatform().openUri(uri);*/
    }

    /** The packet that swings your arm (26.3 replaced it with a hand-less "punch"). */
    public static net.minecraft.network.protocol.Packet<?> swingPacket(net.minecraft.world.InteractionHand hand) {
        //? if >=26.3 {
        /*return net.minecraft.network.protocol.game.ServerboundPunchPacket.INSTANCE;
        *///?} else
        return new net.minecraft.network.protocol.game.ServerboundSwingPacket(hand);
    }

    // ---------------------------------------------------------------- items and world

    /** Whether an item is an axe (26.3 has no AxeItem class; axes are the items tagged as axes). */
    public static boolean isAxe(net.minecraft.world.item.ItemStack stack) {
        //? if >=26.3 {
        /*return stack.is(net.minecraft.tags.ItemTags.AXES);
        *///?} else
        return stack.getItem() instanceof net.minecraft.world.item.AxeItem;
    }

    /** A chunk position's x/z (a record from 26.1, public fields before). */
    public static int chunkX(net.minecraft.world.level.ChunkPos pos) {
        //? if >=26.1 {
        /*return pos.x();
        *///?} else
        return pos.x;
    }

    public static int chunkZ(net.minecraft.world.level.ChunkPos pos) {
        //? if >=26.1 {
        /*return pos.z();
        *///?} else
        return pos.z;
    }

    /** Sets the time of day the client shows (CustomWorld). From 26.1 the time of day is a world clock. */
    public static void setDayTime(net.minecraft.client.multiplayer.ClientLevel level, long dayTime) {
        //? if >=26.1 {
        /*level.dimensionType().defaultClock().ifPresent(clock -> level.clockManager().handleUpdates(level.getGameTime(),
                java.util.Map.of(clock, new net.minecraft.world.clock.ClockNetworkState(dayTime, 0.0F, 0.0F))));
        *///?} else if >=1.21.2 {
        level.setTimeFromServer(level.getGameTime(), dayTime, false);
        //?} else
        /*level.setDayTime(dayTime);*/
    }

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

    // ---------------------------------------------------------------- ids

    /** A resource id (new ResourceLocation(...) before 1.21). */
    public static Identifier id(String namespace, String path) {
        //? if >=1.21 {
        return Identifier.fromNamespaceAndPath(namespace, path);
        //?} else
        /*return new Identifier(namespace, path);*/
    }

    // ---------------------------------------------------------------- scoreboard

    /** The objective shown under player names (display slots are an enum from 1.20.2). */
    public static net.minecraft.world.scores.Objective belowNameObjective(net.minecraft.world.scores.Scoreboard scoreboard) {
        //? if >=1.20.2 {
        return scoreboard.getDisplayObjective(net.minecraft.world.scores.DisplaySlot.BELOW_NAME);
        //?} else
        /*return scoreboard.getDisplayObjective(net.minecraft.world.scores.Scoreboard.DISPLAY_SLOT_BELOW_NAME);*/
    }

    /** An entity's score in an objective (0 if none). */
    public static int score(net.minecraft.world.scores.Scoreboard scoreboard, net.minecraft.world.entity.Entity entity, net.minecraft.world.scores.Objective objective) {
        //? if >=1.20.3 {
        var info = scoreboard.getPlayerScoreInfo(entity, objective);
        return info == null ? 0 : info.value();
        //?} else
        /*return scoreboard.getOrCreatePlayerScore(entity.getScoreboardName(), objective).getScore();*/
    }

    // ---------------------------------------------------------------- frames and buffers

    /** How far the game is between two ticks (0-1), for smooth drawing. */
    public static float partialTick(boolean ignoreFrozenGame) {
        //? if >=1.21 {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(ignoreFrozenGame);
        //?} else
        /*return Minecraft.getInstance().getFrameTime();*/
    }

    /**
     * A vertex buffer of quads to draw into (POSITION_COLOR or POSITION_TEX_COLOR), finished with {@link #build} and
     * drawn with RendererCompat.draw: the shared tesselator's before 26.1, KeYZ's own from 26.1.
     */
    public static com.mojang.blaze3d.vertex.BufferBuilder beginQuads(com.mojang.blaze3d.vertex.VertexFormat format) {
        //? if >=26.1 {
        /*return free.minced.framework.render.RendererCompat.beginQuads(format);
        *///?} else if >=1.21 {
        return com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, format);
        //?} else {
        /*com.mojang.blaze3d.vertex.BufferBuilder builder = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        builder.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, format);
        return builder;
        *///?}
    }

    /** The finished buffer, or null if nothing was drawn into it. */
    public static com.mojang.blaze3d.vertex.MeshData build(com.mojang.blaze3d.vertex.BufferBuilder builder) {
        //? if >=1.21 {
        return builder.build();
        //?} else {
        /*com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer built = builder.end();
        if (built.isEmpty()) {
            built.release();
            return null;
        }
        return built;
        *///?}
    }

    // ---------------------------------------------------------------- combat and items

    /** Damage left after armour (1.21 added the target and damage source for enchantment effects). */
    public static float damageAfterAbsorb(net.minecraft.world.entity.LivingEntity target, float damage, net.minecraft.world.damagesource.DamageSource source, float armor, float toughness) {
        //? if >=1.21 {
        return net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(target, damage, source, armor, toughness);
        //?} else if >=1.20.5 {
        /*return net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(damage, source, armor, toughness);
        *///?} else
        /*return net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(damage, armor, toughness);*/
    }

    /** "Use item" packet (it carries the view angles from 1.21). */
    public static net.minecraft.network.protocol.game.ServerboundUseItemPacket useItemPacket(net.minecraft.world.InteractionHand hand, int sequence, float yaw, float pitch) {
        //? if >=1.21 {
        return new net.minecraft.network.protocol.game.ServerboundUseItemPacket(hand, sequence, yaw, pitch);
        //?} else
        /*return new net.minecraft.network.protocol.game.ServerboundUseItemPacket(hand, sequence);*/
    }

    /** How long an item can be used (drawn, eaten...), in ticks. */
    public static int useDuration(net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.LivingEntity user) {
        //? if >=1.21 {
        return stack.getUseDuration(user);
        //?} else
        /*return stack.getUseDuration();*/
    }

    /** Ticks a crossbow takes to load. */
    public static int chargeDuration(net.minecraft.world.item.ItemStack crossbow, net.minecraft.world.entity.LivingEntity user) {
        //? if >=1.21 {
        return net.minecraft.world.item.CrossbowItem.getChargeDuration(crossbow, user);
        //?} else
        /*return net.minecraft.world.item.CrossbowItem.getChargeDuration(crossbow);*/
    }

    /** The effects a potion item gives (item data components from 1.20.5, NBT before). */
    public static java.util.List<net.minecraft.world.effect.MobEffectInstance> potionEffects(net.minecraft.world.item.ItemStack stack) {
        //? if >=1.20.5 {
        net.minecraft.world.item.alchemy.PotionContents contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        java.util.List<net.minecraft.world.effect.MobEffectInstance> effects = new java.util.ArrayList<>();
        if (contents != null) contents.getAllEffects().forEach(effects::add);
        return effects;
        //?} else
        /*return net.minecraft.world.item.alchemy.PotionUtils.getMobEffects(stack);*/
    }

    /** An effect instance (effects are registry holders from 1.20.5). */
    public static net.minecraft.world.effect.MobEffectInstance effectInstance(net.minecraft.world.effect.MobEffect effect, int duration, int amplifier) {
        //? if >=1.20.5 {
        return new net.minecraft.world.effect.MobEffectInstance(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), duration, amplifier);
        //?} else
        /*return new net.minecraft.world.effect.MobEffectInstance(effect, duration, amplifier);*/
    }

    /** An item's enchantments as id ("minecraft:protection") -> level. */
    public static java.util.Map<String, Integer> enchantments(net.minecraft.world.item.ItemStack stack) {
        java.util.Map<String, Integer> levels = new java.util.LinkedHashMap<>();
        //? if >=1.20.5 {
        for (var entry : stack.getEnchantments().entrySet()) {
            levels.put(entry.getKey().unwrapKey().map(Compat::keyId).orElse(""), entry.getIntValue());
        }
        //?} else {
        /*net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(stack).forEach((enchantment, level) ->
                levels.put(String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.getKey(enchantment)), level));
        *///?}
        return levels;
    }

    /** The effect of an effect instance (a registry holder from 1.20.5). */
    public static net.minecraft.world.effect.MobEffect effect(net.minecraft.world.effect.MobEffectInstance instance) {
        //? if >=1.20.5 {
        return instance.getEffect().value();
        //?} else
        /*return instance.getEffect();*/
    }

    /** Whether an item can be eaten. */
    public static boolean isFood(net.minecraft.world.item.ItemStack stack) {
        //? if >=1.20.5 {
        return stack.get(net.minecraft.core.component.DataComponents.FOOD) != null;
        //?} else
        /*return stack.getItem().isEdible();*/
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
