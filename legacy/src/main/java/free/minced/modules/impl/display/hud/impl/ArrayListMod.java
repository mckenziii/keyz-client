package free.minced.modules.impl.display.hud.impl;


import free.minced.modules.api.ModuleManager;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.compat.GuiMatrix;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.display.hud.AbstractHUDElement;
import free.minced.modules.impl.display.hud.HUD;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.color.ClientColors;
import free.minced.framework.color.ColorHandler;

import free.minced.framework.font.Fonts;
import free.minced.primary.other.KeyHandler;
import free.minced.compat.GLFW;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** List of the modules you have on, with the key that toggles each one. Top right by default. */
@ModuleDescriptor(name = "ArrayList", category = ModuleCategory.DISPLAY)
public class ArrayListMod extends AbstractHUDElement {
    public final BooleanSetting rightSide = new BooleanSetting("Right Side", this, true);
    public final BooleanSetting showKeybinds = new BooleanSetting("Show Keybinds", this, true);
    public final BooleanSetting hideVisuals = new BooleanSetting("Hide Visuals", this, false);

    @Override
    public void onEvent(Event event) {
        if (event instanceof Render2DEvent e) {
            if (mc.player == null || mc.world == null) return;
            render(e.getStack());
        }
    }

    /** Modules shown: anything you've turned on, except the HUD's own pieces (and visuals, if hidden). */
    private boolean listed(Module module) {
        if (module.getModuleCategory() == ModuleCategory.DISPLAY) return false;
        return !(hideVisuals.isEnabled() && module.getModuleCategory() == ModuleCategory.RENDER);
    }

    private String keybind(Module module) {
        int key = module.getKey();
        if (!showKeybinds.isEnabled() || key == GLFW.GLFW_KEY_UNKNOWN || key == 0) return "";
        return " [" + KeyHandler.getKeyboardKey(key) + "]";
    }

    private float labelWidth(Module module) {
        return Fonts.SEMI_15.getStringWidth(module.getName()) + Fonts.SEMI_15.getStringWidth(keybind(module));
    }

    public List<Module> getValidModules() {
        return ModuleManager.modules.stream().filter(module -> {
                    module.getEnableAnimation().run(module.isEnabled() ? 1 : 0);
                    return module.getEnableAnimation().getValue() > 0.1f && listed(module);
                })
                .sorted(Comparator.comparingDouble(module -> -labelWidth(module))).collect(Collectors.toList());
    }

    @Override
    public void render(GuiMatrix pPoseStack) {
        float offset = 0.0F;
        boolean right = rightSide.isEnabled();
        for (Module module : getValidModules()) {
            float anim = module.getEnableAnimation().getValue();
            String moduleName = module.getName();
            String bind = keybind(module);

            float padding = 4;
            float nameWidth = Fonts.SEMI_15.getStringWidth(moduleName);
            float width = nameWidth + Fonts.SEMI_15.getStringWidth(bind) + padding;
            float height = 7f + padding;

            float y = 35 + offset;
            // the side the list is anchored to; entries slide in from that edge
            float anchor = right ? sr.getScaledWidth().floatValue() - 12f : 12f;
            float x = right ? anchor - width * anim : anchor * anim; // left edge of the entry

            float ycolor = y / Minced.getInstance().getModuleHandler().get(HUD.class).offsetColor.getValue().floatValue();
            java.awt.Color accent = ColorHandler.applyOpacity(getTheme().getAccentColorReverse(anchor, ycolor), 255 * anim);

            DrawHandler.drawBlurredShadow(pPoseStack, x, y + 0.5F, width + 0.5f, height,
                    5, ColorHandler.applyOpacity(ClientColors.getBrighterBackgroundColor(), 255 * anim));
            DrawHandler.drawBlurredShadow(pPoseStack, x - 3, y + 0.5F, 2, height, 2, accent);
            DrawHandler.drawRect(pPoseStack, x - 3, y + 0.5F, 3, height, accent);
            DrawHandler.drawRect(pPoseStack, x, y + 0.5f, width + 0.5f, height, ClientColors.getBrighterBackgroundColor().withAlpha(255 * anim));

            if (anim > 0.05F) {
                Fonts.SEMI_15.drawString(pPoseStack, moduleName, x + 2.5f, y + 4, accent.getRGB());
                if (!bind.isEmpty()) {
                    Fonts.SEMI_15.drawString(pPoseStack, bind, x + 2.5f + nameWidth, y + 4,
                            ColorHandler.applyOpacity(new java.awt.Color(170, 170, 170), 255 * anim).getRGB());
                }
            }

            offset += height * anim;
        }
    }
    @Override
    public float getCornerRadius() {
        return 2;
    }
}