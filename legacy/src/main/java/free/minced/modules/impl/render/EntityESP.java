package free.minced.modules.impl.render;

import free.minced.events.Event;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import java.awt.*;
import java.util.List;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BrewingStandBlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
//? if >=1.12 {
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
//?} else {
/*import net.minecraft.block.Block;
*///?}

/**
 * Outlines blocks you can open: chests, ender chests, shulkers (1.11+), furnaces, hoppers, dispensers/droppers,
 * brewing stands and other containers. Shows through walls. Players are in {@link PlayerESP}, mobs in
 * {@link MobESP}. (Barrels are 1.14+, so there's no "Barrels" entry on these versions.)
 */
@ModuleDescriptor(name = "EntityESP", category = ModuleCategory.RENDER)
public class EntityESP extends Module {

    public final MultiBoxSetting containers = new MultiBoxSetting("Containers", this,
            //? if >=1.12 {
            "Chests", "Ender Chests", "Shulkers", "Furnaces", "Hoppers", "Dispensers", "Brewing Stands", "Other");
            //?} else
            /*"Chests", "Ender Chests", "Furnaces", "Hoppers", "Dispensers", "Brewing Stands", "Other");*/
    /** "Menu" uses your client theme's colour; "By Type" gives each kind of container its own colour. */
    public final ModeSetting colorMode = new ModeSetting("Color", this, "Menu", "Menu", "By Type");
    public final BooleanSetting fill = new BooleanSetting("Fill", this, true);
    public final NumberSetting range = new NumberSetting("Range", this, 64, 16, 256, 8);

    public EntityESP() {
        // everything on by default, so turning the module on always shows something
        containers.getBoolSettings().forEach(s -> s.setEnabled(true));
    }

    @Override
    public void onEvent(Event event) {
        if (!(event instanceof Render3DEvent) || mc.player == null || mc.world == null) return;

        int r = range.getValue().intValue();
        double maxDistSq = (double) r * r;

        List<BlockEntity> blockEntities = mc.world.blockEntities;
        for (int i = 0; i < blockEntities.size(); i++) {
            BlockEntity be = blockEntities.get(i);
            if (be == null || be.isRemoved()) continue;
            String type = typeOf(be);
            if (type == null || !containers.get(type).isEnabled()) continue;

            BlockPos pos = be.getPos();
            if (mc.player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > maxDistSq) continue;

            Box box = boxOf(pos);
            Color color = colorMode.is("Menu") ? getTheme().getAccentColor() : colorOf(type);
            DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(box, color, 2f));
            if (fill.isEnabled()) {
                DrawHandler.FILLED_QUEUE.add(new DrawHandler.FillAction(box,
                        new Color(color.getRed(), color.getGreen(), color.getBlue(), 40)));
            }
        }
    }

    /** Which "Containers" entry a block entity belongs to, or null if it isn't something you can open. */
    private static String typeOf(BlockEntity be) {
        if (be instanceof EnderChestBlockEntity) return "Ender Chests";
        if (be instanceof ChestBlockEntity) return "Chests"; // also trapped chests
        //? if >=1.12 {
        if (be instanceof ShulkerBoxBlockEntity) return "Shulkers";
        //?}
        if (be instanceof FurnaceBlockEntity) return "Furnaces";
        if (be instanceof HopperBlockEntity) return "Hoppers";
        if (be instanceof DispenserBlockEntity) return "Dispensers"; // also droppers
        if (be instanceof BrewingStandBlockEntity) return "Brewing Stands";
        if (be instanceof LockableContainerBlockEntity) return "Other"; // other openable containers
        return null;
    }

    /** The block's outline (selection) box, e.g. the smaller box of a chest, joined with its neighbour if double. */
    private static Box boxOf(BlockPos pos) {
        try {
            //? if >=1.12 {
            Box box = mc.world.getBlockState(pos).method_11722(mc.world, pos);
            //?} else {
            /*Block block = mc.world.getBlockState(pos).getBlock();
            block.setBoundingBox(mc.world, pos);
            Box box = block.getSelectionBox(mc.world, pos);
            *///?}
            if (box != null) return box;
        } catch (RuntimeException ignored) {
        }
        return new Box(pos, pos.add(1, 1, 1));
    }

    private static Color colorOf(String type) {
        return switch (type) {
            case "Chests" -> new Color(255, 170, 40);
            case "Ender Chests" -> new Color(170, 70, 255);
            case "Shulkers" -> new Color(255, 90, 200);
            case "Furnaces" -> new Color(200, 200, 200);
            case "Hoppers" -> new Color(120, 120, 135);
            case "Dispensers" -> new Color(90, 200, 255);
            case "Brewing Stands" -> new Color(255, 230, 70);
            default -> new Color(90, 255, 140);
        };
    }
}
