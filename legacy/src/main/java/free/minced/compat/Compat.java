package free.minced.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.Session;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.FoodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.HeldItemChangeS2CPacket;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
//? if >=1.12 {
import net.minecraft.network.packet.c2s.play.SwingHandC2SPacket;
import net.minecraft.potion.PotionUtil;
import net.minecraft.util.Hand;
//?} else {
/*import net.minecraft.item.PotionItem;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
*///?}

/**
 * What differs between 1.8.9 and 1.12.2, and between them and modern Minecraft (which KeYZ was written for), in
 * one place. The //? blocks are switched by Stonecutter for the version being built.
 */
public final class Compat {
    private Compat() {
    }

    private static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }

    // ---- items ----

    /** True for no item: an empty stack (1.11+) or null (1.8). */
    public static boolean isEmpty(ItemStack stack) {
        //? if >=1.12 {
        return stack == null || stack.isEmpty();
        //?} else
        /*return stack == null || stack.count <= 0 || stack.getItem() == null;*/
    }

    /** The stack's size, 0 for no item. */
    public static int count(ItemStack stack) {
        if (isEmpty(stack)) return 0;
        //? if >=1.12 {
        return stack.getCount();
        //?} else
        /*return stack.count;*/
    }

    /** No item: the empty stack (1.11+) or null (1.8). */
    public static ItemStack emptyStack() {
        //? if >=1.12 {
        return ItemStack.EMPTY;
        //?} else
        /*return null;*/
    }

    /** The elytra item, null on 1.8 (no elytra). */
    //? if >=1.12 {
    public static final net.minecraft.item.Item ELYTRA = net.minecraft.item.Items.ELYTRA;
    //?} else
    /*public static final net.minecraft.item.Item ELYTRA = null;*/

    public static boolean isElytra(ItemStack stack) {
        return ELYTRA != null && !isEmpty(stack) && stack.getItem() == ELYTRA;
    }

    /** Where an armor item goes: 0 feet, 1 legs, 2 chest, 3 head; -1 for anything else. */
    public static int armorPiece(ItemStack stack) {
        if (isEmpty(stack) || !(stack.getItem() instanceof net.minecraft.item.ArmorItem)) return -1;
        net.minecraft.item.ArmorItem armor = (net.minecraft.item.ArmorItem) stack.getItem();
        //? if >=1.12 {
        return armor.field_12275.ordinal() - 2;
        //?} else
        /*return 3 - armor.slot;*/
    }

    /** How fast the stack mines the block (1 for no speed-up). */
    public static float miningSpeed(ItemStack stack, net.minecraft.block.BlockState state) {
        if (isEmpty(stack)) return 1.0F;
        //? if >=1.12 {
        return stack.getBlockBreakingSpeed(state);
        //?} else
        /*return stack.getMiningSpeedMultiplier(state.getBlock());*/
    }

    /** Worn armor, feet, legs, chest, head (empty/null where nothing's worn). */
    public static List<ItemStack> armor(net.minecraft.entity.LivingEntity entity) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < 4; i++) out.add(armorSlot(entity, i));
        return out;
    }

    /** One armor slot: 0 feet, 1 legs, 2 chest, 3 head. */
    public static ItemStack armorSlot(net.minecraft.entity.LivingEntity entity, int slot) {
        //? if >=1.12 {
        return entity.getStack(net.minecraft.entity.EquipmentSlot.values()[2 + slot]);
        //?} else
        /*return entity.getArmorSlot(slot);*/
    }

    public static ItemStack mainHand(net.minecraft.entity.LivingEntity entity) {
        //? if >=1.12 {
        return entity.getMainHandStack();
        //?} else
        /*return entity.getStackInHand();*/
    }

    /** The offhand item; there's no offhand on 1.8 (null there). */
    public static ItemStack offHand(net.minecraft.entity.LivingEntity entity) {
        //? if >=1.12 {
        return entity.getOffHandStack();
        //?} else
        /*return null;*/
    }

    /** The bottom entity of a stack of riders (the entity itself when it rides nothing). */
    public static Entity rootVehicle(Entity entity) {
        //? if >=1.12 {
        return entity.getRootVehicle();
        //?} else {
        /*Entity root = entity;
        while (root.vehicle != null) root = root.vehicle;
        return root;
        *///?}
    }

    /** Can the entity be hit by a player's ray (not a spectator, has collision)? */
    public static boolean canHit(Entity entity) {
        return entity.collides() && !(entity instanceof PlayerEntity && ((PlayerEntity) entity).isSpectator());
    }

    public static boolean isFood(ItemStack stack) {
        return !isEmpty(stack) && stack.getItem() instanceof FoodItem;
    }

    public static int useDuration(ItemStack stack, Entity user) {
        return isEmpty(stack) ? 0 : stack.getMaxUseTime();
    }

    /** Enchantments on a stack by registry name ("minecraft:sharpness") with their levels. */
    public static Map<String, Integer> enchantments(ItemStack stack) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (isEmpty(stack)) return out;
        //? if >=1.12 {
        for (Map.Entry<Enchantment, Integer> e : EnchantmentHelper.get(stack).entrySet()) {
            Identifier id = Enchantment.REGISTRY.getIdentifier(e.getKey());
            out.put(id == null ? e.getKey().getTranslationKey() : id.toString(), e.getValue());
        }
        //?} else {
        /*for (Map.Entry<Integer, Integer> e : EnchantmentHelper.get(stack).entrySet()) {
            Enchantment enchantment = Enchantment.byRawId(e.getKey());
            if (enchantment != null) out.put(enchantment.getTranslationKey(), e.getValue());
        }
        *///?}
        return out;
    }

    /** A potion stack's effects. */
    public static List<StatusEffectInstance> potionEffects(ItemStack stack) {
        if (isEmpty(stack)) return new ArrayList<>();
        //? if >=1.12 {
        return PotionUtil.getPotionEffects(stack);
        //?} else {
        /*if (!(stack.getItem() instanceof PotionItem)) return new ArrayList<>();
        List<StatusEffectInstance> effects = ((PotionItem) stack.getItem()).getCustomPotionEffects(stack);
        return effects == null ? new ArrayList<>() : effects;
        *///?}
    }

    public static StatusEffectInstance effectInstance(StatusEffect effect, int duration, int amplifier) {
        //? if >=1.12 {
        return new StatusEffectInstance(effect, duration, amplifier);
        //?} else
        /*return new StatusEffectInstance(effect.id, duration, amplifier);*/
    }

    /** Has the entity got the effect? False for effects that don't exist on this version (null in Effects). */
    public static boolean hasEffect(net.minecraft.entity.LivingEntity entity, StatusEffect effect) {
        return effect != null && entity.hasStatusEffect(effect);
    }

    public static StatusEffect effect(StatusEffectInstance instance) {
        return instance.getEffectType();
    }

    // ---- inventory ----

    public static int selectedSlot(PlayerInventory inventory) {
        return inventory.selectedSlot;
    }

    public static void setSelectedSlot(PlayerInventory inventory, int slot) {
        inventory.selectedSlot = slot;
    }

    public static int heldSlot(HeldItemChangeS2CPacket packet) {
        return packet.getSlot();
    }

    // ---- packets ----

    public static PlayerMoveC2SPacket movePos(double x, double y, double z, boolean onGround, boolean horizontalCollision) {
        return new PlayerMoveC2SPacket.PositionOnly(x, y, z, onGround);
    }

    public static PlayerMoveC2SPacket movePosRot(double x, double y, double z, float yaw, float pitch, boolean onGround, boolean horizontalCollision) {
        return new PlayerMoveC2SPacket.Both(x, y, z, yaw, pitch, onGround);
    }

    //? if >=1.12 {
    /** "Use the item in this hand" (eat, throw, drink, draw), like a right click in the air. */
    public static Packet<?> useItemPacket(Hand hand, int sequence, float yaw, float pitch) {
        return new SwingHandC2SPacket(hand);
    }
    //?} else {
    /*/^* "Use the held item" (eat, throw, drink, draw), like a right click in the air. ^/
    public static Packet<?> useItemPacket(ItemStack held) {
        return new PlayerInteractBlockC2SPacket(held);
    }
    *///?}

    // ---- players and profiles ----

    public static String profileName(GameProfile profile) {
        return profile.getName();
    }

    public static UUID profileId(GameProfile profile) {
        return profile.getId();
    }

    public static PropertyMap profileProperties(GameProfile profile) {
        return profile.getProperties();
    }

    public static Identifier skinTexture(PlayerListEntry info) {
        return info.getSkinTexture();
    }

    public static Identifier skinTexture(AbstractClientPlayerEntity player) {
        return player.getSkinId();
    }

    public static GameProfile gameProfile() {
        return mc().getSession().getProfile();
    }

    public static MinecraftSessionService sessionService() {
        return mc().getSessionService();
    }

    /** An offline session (no access token) for a name and id, for the account switcher. */
    public static Session offlineUser(String name, UUID id) {
        return new Session(name, id.toString().replace("-", ""), "0", "legacy");
    }

    /** A player's signed skin textures from Mojang's session server: {value, signature}, or null. */
    public static String[] signedTextures(UUID id) {
        try {
            GameProfile profile = sessionService().fillProfileProperties(new GameProfile(id, null), true);
            for (Property property : profile.getProperties().get("textures")) {
                return new String[]{property.getValue(), property.getSignature()};
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    // ---- game state ----

    public static boolean debugScreenShown() {
        return mc().options.debugEnabled;
    }

    /** No GLFW window handle on old versions; GLFW calls in {@link GLFW} ignore it. */
    public static long window() {
        return 0L;
    }

    /** Is a key (GLFW key code) held? */
    public static boolean isKeyDown(int key) {
        return GLFW.glfwGetKey(0L, key) == GLFW.GLFW_PRESS;
    }

    /** How far between the last tick and the next the current frame is, 0-1. */
    public static float partialTick(boolean ignoreFrozenGame) {
        //? if >=1.12 {
        return mc().method_12143();
        //?} else
        /*return ((free.minced.mixin.accesors.IMinecraftClient) mc()).getTicker().tickDelta;*/
    }

    public static String minecraftVersion() {
        //? if >=1.12 {
        return "1.12.2";
        //?} else
        /*return "1.8.9";*/
    }

    public static int minY(World world) {
        return 0;
    }

    public static Identifier id(String namespace, String path) {
        return new Identifier(namespace, path);
    }

    // ---- camera (old versions keep it in the entity render dispatcher) ----

    /** Where the camera's entity is drawn from this frame: world drawing is relative to this point. */
    public static Vec3d cameraPos() {
        net.minecraft.client.render.entity.EntityRenderDispatcher d = mc().getEntityRenderManager();
        return new Vec3d(d.cameraX, d.cameraY, d.cameraZ);
    }

    public static float cameraYaw() {
        return mc().getEntityRenderManager().yaw;
    }

    public static float cameraPitch() {
        return mc().getEntityRenderManager().pitch;
    }

    public static BlockPos cameraBlockPos() {
        return new BlockPos(cameraPos());
    }

    // ---- scoreboard ----

    /** The objective shown below players' names, or null. */
    public static ScoreboardObjective belowNameObjective(Scoreboard scoreboard) {
        return scoreboard.getObjectiveForSlot(2);
    }

    public static int score(Scoreboard scoreboard, Entity entity, ScoreboardObjective objective) {
        String name = entity instanceof PlayerEntity ? ((PlayerEntity) entity).getGameProfile().getName() : entity.getUuid().toString();
        return scoreboard.getPlayerScore(name, objective).getScore();
    }

    // ---- textures and text ----

    public static NativeImageBackedTexture dynamicTexture(String name, BufferedImage image) {
        return new NativeImageBackedTexture(image);
    }

    /** The OpenGL id of a loaded texture (0 if none). */
    public static int glTextureId(net.minecraft.client.texture.Texture texture) {
        return texture == null ? 0 : texture.getGlId();
    }

    public static HoverEvent showText(Text text) {
        return new HoverEvent(HoverEvent.Action.SHOW_TEXT, text);
    }

    // ---- item cooldowns (1.9+) ----

    public static boolean onCooldown(PlayerEntity player, ItemStack stack) {
        //? if >=1.12 {
        return !isEmpty(stack) && player.getItemCooldownManager().method_11382(stack.getItem());
        //?} else
        /*return false;*/
    }

    // ---- ray casts (old Minecraft has one hit result class for misses, blocks and entities) ----

    /**
     * The first block (its outline shape, like the crosshair) on the segment from start to end; fluids count when
     * {@code fluids}. Never null: a miss is a MISS result at {@code end}, like modern Minecraft's raycast.
     */
    public static net.minecraft.util.hit.BlockHitResult raycastBlocks(Vec3d start, Vec3d end, boolean fluids) {
        net.minecraft.util.hit.BlockHitResult hit = mc().world == null ? null : mc().world.rayTrace(start, end, fluids, false, false);
        return hit != null ? hit : new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.hit.BlockHitResult.Type.MISS, end,
                net.minecraft.util.math.Direction.UP, new BlockPos(end));
    }

    /**
     * The nearest entity (passing {@code filter}, within {@code box}) the segment from start to end passes through,
     * like modern ProjectileUtil.raycast: an ENTITY result at the point it enters the entity's box, or null.
     * {@code maxDistanceSq} limits how far from start the hit may be.
     */
    public static net.minecraft.util.hit.BlockHitResult raycastEntity(Entity source, Vec3d start, Vec3d end, net.minecraft.util.math.Box box,
                                                                      java.util.function.Predicate<Entity> filter, double maxDistanceSq) {
        if (mc().world == null) return null;
        double best = maxDistanceSq;
        Entity bestEntity = null;
        Vec3d bestPos = null;
        for (Entity entity : mc().world.getEntitiesIn(source, box, e -> e != null && filter.test(e))) {
            float margin = entity.getTargetingMargin();
            net.minecraft.util.math.Box hitBox = entity.getBoundingBox().expand(margin, margin, margin);
            net.minecraft.util.hit.BlockHitResult hit = hitBox.method_585(start, end);
            if (hitBox.contains(start)) {
                if (best >= 0.0) {
                    bestEntity = entity;
                    bestPos = hit == null ? start : hit.pos;
                    best = 0.0;
                }
            } else if (hit != null) {
                double distance = start.squaredDistanceTo(hit.pos);
                if (distance < best || best == 0.0 && bestEntity == null) {
                    bestEntity = entity;
                    bestPos = hit.pos;
                    best = distance;
                }
            }
        }
        return bestEntity == null ? null : new net.minecraft.util.hit.BlockHitResult(bestEntity, bestPos);
    }
}
