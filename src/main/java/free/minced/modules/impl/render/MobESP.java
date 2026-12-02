package free.minced.modules.impl.render;

import free.minced.events.Event;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.color.CustomColor;
import free.minced.framework.font.Fonts;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=26.2 {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Outlines mobs through walls. Blacklist mode shows every mob except the ticked ones;
 * Whitelist mode shows only the ticked ones. Outlines use your menu's theme colour (or red/green by type).
 */
@ModuleDescriptor(name = "MobESP", category = ModuleCategory.RENDER)
public class MobESP extends Module {

    /** Entries in the "Mobs" list and the mob types each one covers. */
    private static final Map<String, List<EntityType<?>>> GROUPS = new LinkedHashMap<>();
    private static final String OTHER_HOSTILE = "Other Hostile", OTHER_PASSIVE = "Other Passive";

    static {
        GROUPS.put("Zombies", List.of(EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED, EntityType.ZOMBIE_VILLAGER));
        //? if >=1.20.5 {
        GROUPS.put("Skeletons", List.of(EntityType.SKELETON, EntityType.STRAY, EntityType.BOGGED, EntityType.WITHER_SKELETON));
        //?} else
        /*GROUPS.put("Skeletons", List.of(EntityType.SKELETON, EntityType.STRAY, EntityType.WITHER_SKELETON));*/
        GROUPS.put("Creepers", List.of(EntityType.CREEPER));
        GROUPS.put("Spiders", List.of(EntityType.SPIDER, EntityType.CAVE_SPIDER));
        GROUPS.put("Endermen", List.of(EntityType.ENDERMAN, EntityType.ENDERMITE));
        GROUPS.put("Witches", List.of(EntityType.WITCH));
        GROUPS.put("Slimes", List.of(EntityType.SLIME, EntityType.MAGMA_CUBE));
        GROUPS.put("Phantoms", List.of(EntityType.PHANTOM));
        GROUPS.put("Illagers", List.of(EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.EVOKER, EntityType.VEX, EntityType.RAVAGER, EntityType.ILLUSIONER));
        GROUPS.put("Piglins", List.of(EntityType.PIGLIN, EntityType.PIGLIN_BRUTE, EntityType.ZOMBIFIED_PIGLIN));
        GROUPS.put("Hoglins", List.of(EntityType.HOGLIN, EntityType.ZOGLIN));
        GROUPS.put("Blazes", List.of(EntityType.BLAZE));
        GROUPS.put("Ghasts", List.of(EntityType.GHAST));
        GROUPS.put("Guardians", List.of(EntityType.GUARDIAN, EntityType.ELDER_GUARDIAN));
        GROUPS.put("Shulkers", List.of(EntityType.SHULKER));
        GROUPS.put("Silverfish", List.of(EntityType.SILVERFISH));
        //? if >=1.20.3 {
        GROUPS.put("Breezes", List.of(EntityType.BREEZE));
        //?} else
        /*GROUPS.put("Breezes", List.of());*/
        GROUPS.put("Wardens", List.of(EntityType.WARDEN));
        GROUPS.put("Bosses", List.of(EntityType.WITHER, EntityType.ENDER_DRAGON));
        GROUPS.put(OTHER_HOSTILE, List.of());
        GROUPS.put("Villagers", List.of(EntityType.VILLAGER, EntityType.WANDERING_TRADER));
        GROUPS.put("Golems", List.of(EntityType.IRON_GOLEM, EntityType.SNOW_GOLEM));
        GROUPS.put("Cows", List.of(EntityType.COW, EntityType.MOOSHROOM));
        GROUPS.put("Pigs", List.of(EntityType.PIG));
        GROUPS.put("Sheep", List.of(EntityType.SHEEP));
        GROUPS.put("Chickens", List.of(EntityType.CHICKEN));
        GROUPS.put("Horses", List.of(EntityType.HORSE, EntityType.DONKEY, EntityType.MULE, EntityType.SKELETON_HORSE,
                EntityType.ZOMBIE_HORSE, EntityType.LLAMA, EntityType.TRADER_LLAMA, EntityType.CAMEL));
        GROUPS.put("Wolves", List.of(EntityType.WOLF));
        GROUPS.put("Cats", List.of(EntityType.CAT, EntityType.OCELOT));
        GROUPS.put("Water Mobs", List.of(EntityType.SQUID, EntityType.GLOW_SQUID, EntityType.DOLPHIN, EntityType.COD, EntityType.SALMON,
                EntityType.PUFFERFISH, EntityType.TROPICAL_FISH, EntityType.TURTLE, EntityType.AXOLOTL));
        GROUPS.put(OTHER_PASSIVE, List.of());
    }

    public final ModeSetting mode = new ModeSetting("Mode", this, "Blacklist", "Blacklist", "Whitelist");
    public final MultiBoxSetting mobs = new MultiBoxSetting("Mobs", this, GROUPS.keySet().toArray(String[]::new));
    public final ModeSetting outline = new ModeSetting("Outline", this, "Glow", "Glow", "Box", "Both");
    /** "Menu" uses your client theme's colour; "By Type" makes hostile mobs red and the rest green. */
    public final ModeSetting colorMode = new ModeSetting("Color", this, "Menu", "Menu", "By Type");
    public final BooleanSetting names = new BooleanSetting("Names", this, false);
    public final NumberSetting range = new NumberSetting("Range", this, 96, 16, 256, 8);

    /** The "Mobs" entry this mob falls under. */
    private static String groupOf(Entity e) {
        for (Map.Entry<String, List<EntityType<?>>> group : GROUPS.entrySet()) {
            if (group.getValue().contains(e.getType())) return group.getKey();
        }
        return e instanceof Enemy ? OTHER_HOSTILE : OTHER_PASSIVE;
    }

    private boolean shows(Entity e) {
        if (!(e instanceof Mob) || mc.player == null) return false;
        double r = range.getValue().doubleValue();
        if (mc.player.distanceToSqr(e) > r * r) return false;
        boolean ticked = mobs.get(groupOf(e)).isEnabled();
        return mode.is("Whitelist") == ticked;
    }

    private Color colorOf(Entity e) {
        if (colorMode.is("Menu")) return getTheme().getAccentColor();
        return e instanceof Enemy ? new Color(255, 60, 60) : new Color(80, 255, 120);
    }

    /** RGB for the glow outline, or -1 if this mob shouldn't glow. Used by the outline mixins. */
    public int glowColor(Entity e) {
        if (!(outline.is("Glow") || outline.is("Both")) || !shows(e)) return -1;
        return colorOf(e).getRGB() & 0xFFFFFF;
    }

    @Override
    public void onEvent(Event event) {
        if (mc.player == null || mc.level == null) return;

        if (event instanceof Render3DEvent && (outline.is("Box") || outline.is("Both"))) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (!shows(e)) continue;
                DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(DrawHandler.interpolatedBox(e).inflate(0.05), colorOf(e), 2f));
            }
        }

        if (event instanceof Render2DEvent ev && names.isEnabled()) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (!shows(e)) continue;
                AABB box = DrawHandler.interpolatedBox(e);
                Vec3 screen = DrawHandler.projectCoordinates(new Vec3((box.minX + box.maxX) / 2, box.maxY + 0.35, (box.minZ + box.maxZ) / 2));
                if (screen.z <= 0 || screen.z >= 1) continue;
                Mob mob = (Mob) e;
                String text = mob.getDisplayName().getString() + " " + Math.round(mob.getHealth());
                float width = Fonts.SEMI_14.getStringWidth(text) + 4;
                float x = (float) screen.x - width / 2, y = (float) screen.y - 9;
                DrawHandler.drawRect(ev.getStack(), x, y, width, 9, new CustomColor(22, 22, 22).withAlpha(155));
                Fonts.SEMI_14.drawString(ev.getStack(), text, x + 2, y + 2.5f, colorOf(e).getRGB());
            }
        }
    }
}
