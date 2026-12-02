package free.minced.framework.interfaces.impl.module;

import free.minced.compat.GuiMatrix;
import free.minced.Minced;
import free.minced.framework.animation.normal.Animation;
import free.minced.framework.animation.normal.Easing;
import free.minced.framework.color.ClientColors;
import free.minced.framework.font.Fonts;
import free.minced.framework.interfaces.api.MenuComponent;
import free.minced.framework.interfaces.api.SettingComponent;
import free.minced.framework.interfaces.impl.settings.BindSettingComponent;
import free.minced.framework.interfaces.impl.settings.BooleanSettingComponent;
import free.minced.framework.interfaces.impl.settings.NumberSettingComponent;
import free.minced.framework.interfaces.impl.settings.StringSettingComponent;
import free.minced.framework.interfaces.impl.settings.mode.ModeSettingComponent;
import free.minced.framework.interfaces.impl.settings.multibox.MultiBoxSettingComponent;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.primary.other.KeyHandler;
import free.minced.systems.setting.Setting;
import free.minced.systems.setting.impl.*;
import free.minced.compat.DrawContext;
import free.minced.compat.GLFW;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A single module row inside a {@link free.minced.framework.interfaces.impl.panel.CategoryPanel}.
 * <p>
 * Left click toggles the module, right click opens the settings dropdown,
 * middle click starts key binding.
 */
public class ModuleComponent extends MenuComponent {
    public static final float ROW_HEIGHT = 16;
    private static final float SETTING_SPACING = 5;
    private static final float SETTINGS_PADDING = 4;
    private final Module module;
    public final ArrayList<SettingComponent> settings = new ArrayList<>();
    /**
     * Settings that were fully visible on the last frame (only these accept input).
     */
    private final List<SettingComponent> visibleSettings = new ArrayList<>();
    private boolean expanded;
    private boolean binding;
    private boolean rowVisible;
    private boolean hoveringRow;
    // animations
    private final Animation toggleAnimation = new Animation(Easing.EASE_OUT_CUBIC, 250);
    private final Animation hoverAnimation = new Animation(Easing.EASE_OUT_CUBIC, 150);
    private final Animation expandAnimation = new Animation(Easing.EASE_OUT_CUBIC, 300);
    private final Animation revealAnimation = new Animation(Easing.EASE_OUT_CUBIC, 160);

    public ModuleComponent(Module module) {
        for (Setting setting : module.getSettings()) {
            if (setting instanceof BooleanSetting) {
                settings.add(new BooleanSettingComponent(setting, this));
            } else if (setting instanceof NumberSetting) {
                settings.add(new NumberSettingComponent(setting, this));
            } else if (setting instanceof ModeSetting) {
                settings.add(new ModeSettingComponent(setting, this));
            } else if (setting instanceof MultiBoxSetting) {
                settings.add(new MultiBoxSettingComponent(setting, this));
            } else if (setting instanceof StringSetting) {
                settings.add(new StringSettingComponent(setting, this));
            } else if (setting instanceof BindSetting) {
                settings.add(new BindSettingComponent(setting, this));
            }
        }
        this.module = module;
        toggleAnimation.setValue(module.isEnabled() ? 1 : 0);
    }

    @Override
    public void init() {
        binding = false;
        for (SettingComponent component : settings) {
            component.init();
        }
        super.init();
    }

    public boolean hasSettings() {
        return !settings.isEmpty();
    }

    private boolean isSettingHidden(SettingComponent component) {
        return component.getSetting() != null && component.getSetting().getHideCondition() != null && component.getSetting().getHideCondition().getAsBoolean();
    }

    /**
     * Full height of the settings dropdown when completely open.
     */
    private float getSettingsHeight() {
        float h = 0;
        for (SettingComponent component : settings) {
            if (isSettingHidden(component)) continue;
            h += component.getHeight() + SETTING_SPACING;
        }
        return h == 0 ? 0 : h + SETTINGS_PADDING * 2 - SETTING_SPACING;
    }

    /**
     * Height this row currently occupies in the panel (row + animated settings).
     */
    public float getAnimatedHeight() {
        expandAnimation.run(expanded && hasSettings() ? 1 : 0);
        return ROW_HEIGHT + getSettingsHeight() * clamp01(expandAnimation.getValue());
    }

    /**
     * Renders the row.
     *
     * @param clipTop    top of the visible area of the panel body
     * @param clipBottom bottom of the visible area of the panel body
     */
    public void render(DrawContext ctx, float x, float y, float width, float clipTop, float clipBottom, int mouseX, int mouseY) {
        float guiAlpha = getClickGUI().getAlpha().getValue();
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = getAnimatedHeight();
        visibleSettings.clear();
        // a row is only drawn when it sits fully inside the panel body, it then fades in
        rowVisible = y >= clipTop - 0.5F && y + ROW_HEIGHT <= clipBottom + 0.5F;
        revealAnimation.run(rowVisible ? 1 : 0);
        if (!rowVisible) {
            hoveringRow = false;
            return;
        }
        float alpha = guiAlpha * clamp01(revealAnimation.getValue());
        if (alpha < 0.02F) return;
        hoveringRow = isHovered(x, y, width, ROW_HEIGHT, mouseX, mouseY);
        toggleAnimation.run(module.isEnabled() ? 1 : 0);
        hoverAnimation.run(hoveringRow ? 1 : 0);
        float toggle = clamp01(toggleAnimation.getValue());
        float hover = clamp01(hoverAnimation.getValue());
        Color first = ClientColors.getFirstColor();
        Color second = ClientColors.getSecondColor();
        Color font = ClientColors.getFontColor();
        float inset = 3;
        float rowX = x + inset;
        float rowW = width - inset * 2;
        float rowY = y + 1;
        float rowH = ROW_HEIGHT - 2;
        // enabled background (accent gradient)
        if (toggle > 0.01F) {
            DrawHandler.drawRoundGradient(GuiMatrix.of(ctx), rowX, rowY, rowW, rowH, 3, alpha(first, 70 * toggle * alpha), alpha(first, 70 * toggle * alpha), alpha(second, 25 * toggle * alpha), alpha(second, 25 * toggle * alpha));
            // accent bar on the left
            DrawHandler.drawRound(GuiMatrix.of(ctx), rowX, rowY + 3, 1.5F, (rowH - 6), 0.75F, alpha(first, 255 * toggle * alpha));
        }
        // hover highlight
        if (hover > 0.01F) {
            DrawHandler.drawRound(GuiMatrix.of(ctx), rowX, rowY, rowW, rowH, 3, alpha(font, 14 * hover * alpha));
        }
        if (alpha > 0.05F) {
            // name / bind state
            String text = binding ? "Press a key..." : module.getName();
            float textAlpha = (150 + 105 * Math.max(toggle, hover * 0.6F)) * alpha;
            float textX = rowX + 5 + 2 * toggle;
            Fonts.SEMI_14.drawString(GuiMatrix.of(ctx), text, textX, y + ROW_HEIGHT / 2.0F - 2.5F, (binding ? alpha(first, 255 * alpha) : alpha(font, textAlpha)).getRGB());
            float rightX = rowX + rowW - 5;
            // settings indicator: animated plus -> minus
            if (hasSettings()) {
                float open = clamp01(expandAnimation.getValue());
                float size = 5;
                float cx = rightX - size / 2.0F;
                float cy = y + ROW_HEIGHT / 2.0F;
                Color indicator = alpha(open > 0.5F ? first : font, (120 + 135 * Math.max(open, hover)) * alpha);
                DrawHandler.drawRound(GuiMatrix.of(ctx), cx - size / 2.0F, cy - 0.5F, size, 1, 0.5F, indicator);
                float vertical = size * (1 - open);
                if (vertical > 0.2F) {
                    DrawHandler.drawRound(GuiMatrix.of(ctx), cx - 0.5F, cy - vertical / 2.0F, 1, vertical, 0.5F, indicator);
                }
                rightX -= size + 5;
            }
            // current key bind
            if (!binding && module.getKey() > 0 && module.getKey() != GLFW.GLFW_KEY_UNKNOWN) {
                String key = KeyHandler.getKeyboardKey(module.getKey());
                if (key != null && !key.isEmpty()) {
                    float kw = Fonts.SEMI_12.getStringWidth(key) + 6;
                    DrawHandler.drawRound(GuiMatrix.of(ctx), rightX - kw, y + ROW_HEIGHT / 2.0F - 4.5F, kw, 9, 2, alpha(ClientColors.getSecondaryBackgroundColor(), 200 * alpha));
                    Fonts.SEMI_12.drawString(GuiMatrix.of(ctx), key, rightX - kw + 3, y + ROW_HEIGHT / 2.0F - 2.0F, alpha(font, 170 * alpha).getRGB());
                }
            }
        }
        // settings dropdown
        float open = clamp01(expandAnimation.getValue());
        if (open > 0.01F && hasSettings()) {
            float areaY = y + ROW_HEIGHT;
            float areaBottom = Math.min(y + height, clipBottom);
            float areaH = areaBottom - areaY;
            if (areaH > 0.5F) {
                // background of the settings area
                DrawHandler.drawRound(GuiMatrix.of(ctx), rowX, areaY, rowW, areaH, 3, alpha(ClientColors.getSecondaryBackgroundColor(), 110 * alpha * open));
                DrawHandler.drawRound(GuiMatrix.of(ctx), rowX, areaY + 2, 1, Math.max(0, areaH - 4), 0.5F, alpha(first, 140 * alpha * open));
            }
            float offset = SETTINGS_PADDING;
            for (SettingComponent component : settings) {
                if (isSettingHidden(component)) continue;
                float settingY = areaY + offset;
                float settingBottom = settingY + component.getHeight();
                offset += component.getHeight() + SETTING_SPACING;
                // only render settings that are fully revealed by the dropdown animation
                if (settingY < clipTop || settingBottom > areaBottom + 0.5F) continue;
                component.render(ctx, x + 5, settingY, mouseX, mouseY);
                visibleSettings.add(component);
            }
        }
    }

    /**
     * @return true if the click was consumed by this row or its settings
     */
    public boolean handleClick(double mouseX, double mouseY, int button) {
        if (!rowVisible) return false;
        if (isHovered(x, y, width, ROW_HEIGHT, mouseX, mouseY)) {
            switch (button) {
                case 0 -> module.toggle();
                case 1 -> {
                    if (hasSettings()) expanded = !expanded;
                }
                case 2 -> binding = true;
            }
            return true;
        }
        boolean consumed = false;
        for (SettingComponent component : new ArrayList<>(visibleSettings)) {
            component.mouseClicked(mouseX, mouseY, button);
            if (component.isHoveringClickableArea()) consumed = true;
        }
        return consumed || isHovered(x, y, width, height, mouseX, mouseY);
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        handleClick(mouseX, mouseY, button);
    }

    @Override
    public void keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                module.setKey(0);
            } else {
                module.setKey(keyCode);
            }
            binding = false;
            Minced.getInstance().getConfigHandler().saveAutoCfg();
            return;
        }
        for (SettingComponent component : visibleSettings) {
            component.keyPressed(keyCode, scanCode, modifiers);
        }
        super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        // released for every setting of an open module so sliders never get stuck in drag mode
        if (expanded || !visibleSettings.isEmpty()) {
            for (SettingComponent component : settings) {
                component.mouseReleased(mouseX, mouseY, button);
            }
        }
        super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void charTyped(char codePoint, int modifiers) {
        for (SettingComponent component : visibleSettings) {
            component.charTyped(codePoint, modifiers);
        }
        super.charTyped(codePoint, modifiers);
    }

    private static float clamp01(float v) {
        return Math.max(0, Math.min(1, v));
    }

    private static Color alpha(Color c, float a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.max(0, Math.min(255, a)));
    }

    public Module getModule() {
        return this.module;
    }

    public ArrayList<SettingComponent> getSettings() {
        return this.settings;
    }

    /**
     * Settings that were fully visible on the last frame (only these accept input).
     */
    public List<SettingComponent> getVisibleSettings() {
        return this.visibleSettings;
    }

    public boolean isExpanded() {
        return this.expanded;
    }

    public boolean isBinding() {
        return this.binding;
    }

    public boolean isRowVisible() {
        return this.rowVisible;
    }

    public boolean isHoveringRow() {
        return this.hoveringRow;
    }

    public Animation getToggleAnimation() {
        return this.toggleAnimation;
    }

    public Animation getHoverAnimation() {
        return this.hoverAnimation;
    }

    public Animation getExpandAnimation() {
        return this.expandAnimation;
    }

    public Animation getRevealAnimation() {
        return this.revealAnimation;
    }
}
