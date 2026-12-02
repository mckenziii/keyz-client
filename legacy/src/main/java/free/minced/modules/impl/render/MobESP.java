package free.minced.modules.impl.render;

import free.minced.compat.J8;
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.EndermiteEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.GuardianEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.SilverfishEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.mob.ZombiePigmanEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.OcelotEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.SnowGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
//? if >=1.12 {
import net.minecraft.entity.AbstractHorseEntity;
import net.minecraft.entity.EvocationIllagerEntity;
import net.minecraft.entity.IllusionIllagerEntity;
import net.minecraft.entity.ShulkerEntity;
import net.minecraft.entity.StrayEntity;
import net.minecraft.entity.VexEntity;
import net.minecraft.entity.VindicationIllagerEntity;
import net.minecraft.entity.WhitherSkeletonEntity;
//?} else {
/*import net.minecraft.entity.passive.HorseBaseEntity;
*///?}

/**
 * Outlines mobs through walls. Blacklist mode shows every mob except the ticked ones;
 * Whitelist mode shows only the ticked ones. Outlines use your menu's theme colour (or red/green by type).
 * <p>
 * Old Minecraft has no entity type registry objects, so the groups are entity classes; a mob belongs to the group of
 * its most specific listed class (a zombie pigman is in "Piglins" although it is also a zombie). Groups whose mobs
 * came after these versions (phantoms, hoglins, breezes, wardens; illagers and shulkers on 1.8.9) are left out.
 */
@ModuleDescriptor(name = "MobESP", category = ModuleCategory.RENDER)
public class MobESP extends Module {

    /** Entries in the "Mobs" list and the mob classes each one covers (with their subclasses). */
    private static final Map<String, List<Class<?>>> GROUPS = new LinkedHashMap<>();
    /** Each listed class and its entry, for the most-specific lookup. */
    private static final Map<Class<?>, String> GROUP_OF_CLASS = new HashMap<>();
    private static final String OTHER_HOSTILE = "Other Hostile", OTHER_PASSIVE = "Other Passive";

    static {
        GROUPS.put("Zombies", J8.listOf(ZombieEntity.class)); // also husks and zombie villagers
        //? if >=1.12 {
        GROUPS.put("Skeletons", J8.listOf(SkeletonEntity.class, StrayEntity.class, WhitherSkeletonEntity.class));
        //?} else
        /*GROUPS.put("Skeletons", J8.listOf(SkeletonEntity.class));*/
        GROUPS.put("Creepers", J8.listOf(CreeperEntity.class));
        GROUPS.put("Spiders", J8.listOf(SpiderEntity.class)); // also cave spiders
        GROUPS.put("Endermen", J8.listOf(EndermanEntity.class, EndermiteEntity.class));
        GROUPS.put("Witches", J8.listOf(WitchEntity.class));
        GROUPS.put("Slimes", J8.listOf(SlimeEntity.class)); // also magma cubes
        //? if >=1.12 {
        GROUPS.put("Illagers", J8.listOf(EvocationIllagerEntity.class, VindicationIllagerEntity.class, IllusionIllagerEntity.class, VexEntity.class));
        //?}
        GROUPS.put("Piglins", J8.listOf(ZombiePigmanEntity.class));
        GROUPS.put("Blazes", J8.listOf(BlazeEntity.class));
        GROUPS.put("Ghasts", J8.listOf(GhastEntity.class));
        GROUPS.put("Guardians", J8.listOf(GuardianEntity.class)); // also elder guardians
        //? if >=1.12 {
        GROUPS.put("Shulkers", J8.listOf(ShulkerEntity.class));
        //?}
        GROUPS.put("Silverfish", J8.listOf(SilverfishEntity.class));
        GROUPS.put("Bosses", J8.listOf(WitherEntity.class, EnderDragonEntity.class));
        GROUPS.put(OTHER_HOSTILE, J8.listOf());
        GROUPS.put("Villagers", J8.listOf(VillagerEntity.class));
        GROUPS.put("Golems", J8.listOf(IronGolemEntity.class, SnowGolemEntity.class));
        GROUPS.put("Cows", J8.listOf(CowEntity.class)); // also mooshrooms
        GROUPS.put("Pigs", J8.listOf(PigEntity.class));
        GROUPS.put("Sheep", J8.listOf(SheepEntity.class));
        GROUPS.put("Chickens", J8.listOf(ChickenEntity.class));
        //? if >=1.12 {
        // horses, donkeys, mules, skeleton/zombie horses, llamas
        GROUPS.put("Horses", J8.listOf(AbstractHorseEntity.class));
        //?} else
        /*GROUPS.put("Horses", J8.listOf(HorseBaseEntity.class));*/
        GROUPS.put("Wolves", J8.listOf(WolfEntity.class));
        GROUPS.put("Cats", J8.listOf(OcelotEntity.class));
        GROUPS.put("Water Mobs", J8.listOf(WaterCreatureEntity.class)); // squids
        GROUPS.put(OTHER_PASSIVE, J8.listOf());

        for (Map.Entry<String, List<Class<?>>> group : GROUPS.entrySet()) {
            for (Class<?> c : group.getValue()) GROUP_OF_CLASS.put(c, group.getKey());
        }
    }

    public final ModeSetting mode = new ModeSetting("Mode", this, "Blacklist", "Blacklist", "Whitelist");
    public final MultiBoxSetting mobs = new MultiBoxSetting("Mobs", this, GROUPS.keySet().toArray(new String[0]));
    public final ModeSetting outline = new ModeSetting("Outline", this, "Glow", "Glow", "Box", "Both");
    /** "Menu" uses your client theme's colour; "By Type" makes hostile mobs red and the rest green. */
    public final ModeSetting colorMode = new ModeSetting("Color", this, "Menu", "Menu", "By Type");
    public final BooleanSetting names = new BooleanSetting("Names", this, false);
    public final NumberSetting range = new NumberSetting("Range", this, 96, 16, 256, 8);

    /** The "Mobs" entry this mob falls under: its most specific listed class, else hostile/passive. */
    private static String groupOf(Entity e) {
        for (Class<?> c = e.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            String group = GROUP_OF_CLASS.get(c);
            if (group != null) return group;
        }
        return e instanceof Monster ? OTHER_HOSTILE : OTHER_PASSIVE;
    }

    private boolean shows(Entity e) {
        if (!(e instanceof MobEntity) || mc.player == null) return false;
        double r = range.getValue().doubleValue();
        if (mc.player.squaredDistanceTo(e) > r * r) return false;
        boolean ticked = mobs.get(groupOf(e)).isEnabled();
        return mode.is("Whitelist") == ticked;
    }

    private Color colorOf(Entity e) {
        if (colorMode.is("Menu")) return getTheme().getAccentColor();
        return e instanceof Monster ? new Color(255, 60, 60) : new Color(80, 255, 120);
    }

    /** RGB for the glow outline, or -1 if this mob shouldn't glow. Used by the outline mixins. */
    public int glowColor(Entity e) {
        if (!(outline.is("Glow") || outline.is("Both")) || !shows(e)) return -1;
        return colorOf(e).getRGB() & 0xFFFFFF;
    }

    @Override
    public void onEvent(Event event) {
        if (mc.player == null || mc.world == null) return;

        if (event instanceof Render3DEvent && (outline.is("Box") || outline.is("Both"))) {
            for (Entity e : mc.world.getEntities()) {
                if (!shows(e)) continue;
                DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(DrawHandler.interpolatedBox(e).expand(0.05, 0.05, 0.05), colorOf(e), 2f));
            }
        }

        if (event instanceof Render2DEvent ev && names.isEnabled()) {
            for (Entity e : mc.world.getEntities()) {
                if (!shows(e)) continue;
                Box box = DrawHandler.interpolatedBox(e);
                Vec3d screen = DrawHandler.projectCoordinates(new Vec3d((box.minX + box.maxX) / 2, box.maxY + 0.35, (box.minZ + box.maxZ) / 2));
                if (screen.z <= 0 || screen.z >= 1) continue;
                MobEntity mob = (MobEntity) e;
                String text = mob.getName().asUnformattedString() + " " + Math.round(mob.getHealth());
                float width = Fonts.SEMI_14.getStringWidth(text) + 4;
                float x = (float) screen.x - width / 2, y = (float) screen.y - 9;
                DrawHandler.drawRect(ev.getStack(), x, y, width, 9, new CustomColor(22, 22, 22).withAlpha(155));
                Fonts.SEMI_14.drawString(ev.getStack(), text, x + 2, y + 2.5f, colorOf(e).getRGB());
            }
        }
    }
}
