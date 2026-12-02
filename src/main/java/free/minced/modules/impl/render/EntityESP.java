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
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BrewingStandBlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.chunk.WorldChunk;

import java.awt.*;

/**
 * Outlines blocks you can open: chests, ender chests, shulkers, barrels, furnaces, hoppers,
 * dispensers/droppers, brewing stands and other containers. Shows through walls.
 * Players are in {@link PlayerESP}, mobs in {@link MobESP}.
 */
@ModuleDescriptor(name = "EntityESP", category = ModuleCategory.RENDER)
public class EntityESP extends Module {

    public final MultiBoxSetting containers = new MultiBoxSetting("Containers", this,
            "Chests", "Ender Chests", "Shulkers", "Barrels", "Furnaces", "Hoppers", "Dispensers", "Brewing Stands", "Other");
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
        int chunkRadius = (r >> 4) + 1;
        int pcx = mc.player.getBlockX() >> 4, pcz = mc.player.getBlockZ() >> 4;

        for (int cx = pcx - chunkRadius; cx <= pcx + chunkRadius; cx++) {
            for (int cz = pcz - chunkRadius; cz <= pcz + chunkRadius; cz++) {
                if (!mc.world.getChunkManager().isChunkLoaded(cx, cz)) continue;
                WorldChunk chunk = mc.world.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    String type = typeOf(be);
                    if (type == null || !containers.get(type).isEnabled()) continue;

                    BlockPos pos = be.getPos();
                    if (mc.player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > maxDistSq) continue;

                    Box box = boxOf(be, pos);
                    Color color = colorMode.is("Menu") ? getTheme().getAccentColor() : colorOf(type);
                    DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(box, color, 2f));
                    if (fill.isEnabled()) {
                        DrawHandler.FILLED_QUEUE.add(new DrawHandler.FillAction(box,
                                new Color(color.getRed(), color.getGreen(), color.getBlue(), 40)));
                    }
                }
            }
        }
    }

    /** Which "Containers" entry a block entity belongs to, or null if it isn't something you can open. */
    private static String typeOf(BlockEntity be) {
        if (be instanceof EnderChestBlockEntity) return "Ender Chests";
        if (be instanceof ChestBlockEntity) return "Chests"; // also trapped chests
        if (be instanceof ShulkerBoxBlockEntity) return "Shulkers";
        if (be instanceof BarrelBlockEntity) return "Barrels";
        if (be instanceof AbstractFurnaceBlockEntity) return "Furnaces"; // furnace, blast furnace, smoker
        if (be instanceof HopperBlockEntity) return "Hoppers";
        if (be instanceof DispenserBlockEntity) return "Dispensers"; // also droppers
        if (be instanceof BrewingStandBlockEntity) return "Brewing Stands";
        if (be instanceof LockableContainerBlockEntity) return "Other"; // crafters and other openable containers
        return null;
    }

    private static Box boxOf(BlockEntity be, BlockPos pos) {
        VoxelShape shape = be.getCachedState().getOutlineShape(mc.world, pos);
        return shape.isEmpty() ? new Box(pos) : shape.getBoundingBox().offset(pos);
    }

    private static Color colorOf(String type) {
        return switch (type) {
            case "Chests" -> new Color(255, 170, 40);
            case "Ender Chests" -> new Color(170, 70, 255);
            case "Shulkers" -> new Color(255, 90, 200);
            case "Barrels" -> new Color(185, 125, 65);
            case "Furnaces" -> new Color(200, 200, 200);
            case "Hoppers" -> new Color(120, 120, 135);
            case "Dispensers" -> new Color(90, 200, 255);
            case "Brewing Stands" -> new Color(255, 230, 70);
            default -> new Color(90, 255, 140);
        };
    }
}
