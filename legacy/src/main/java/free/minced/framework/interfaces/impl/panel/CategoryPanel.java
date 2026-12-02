package free.minced.framework.interfaces.impl.panel;

import free.minced.compat.GuiMatrix;
import free.minced.framework.animation.normal.Animation;
import free.minced.framework.animation.normal.Easing;
import free.minced.framework.color.ClientColors;
import free.minced.framework.font.Fonts;
import free.minced.framework.interfaces.api.MenuComponent;
import free.minced.framework.interfaces.impl.module.ModuleComponent;
import free.minced.framework.interfaces.impl.theme.ThemeComponent;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.api.ModuleCategory;
import free.minced.systems.theme.Theme;
import free.minced.compat.DrawContext;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A draggable dropdown panel holding every module of one {@link ModuleCategory}.
 * <p>
 * Click the header to expand / collapse it, drag the header to move it,
 * scroll over the body when the list is taller than the screen.
 */
public class CategoryPanel extends MenuComponent {
    public static final float WIDTH = 130;
    public static final float HEADER_HEIGHT = 20;
    private static final float BODY_PADDING = 3;
    private static final float THEME_ROW_HEIGHT = 20;
    private static final float THEME_GAP = 4;
    private final ModuleCategory category;
    private final List<ModuleComponent> modules = new ArrayList<>();
    private final List<ThemeComponent> themes = new ArrayList<>();
    private final List<ThemeComponent> visibleThemes = new ArrayList<>();
    private boolean expanded = true;
    // dragging
    private boolean dragging;
    private boolean dragMoved;
    private float dragOffsetX;
    private float dragOffsetY;
    private float pressX;
    private float pressY;
    // scrolling
    private float scrollTarget;
    private float scroll;
    private float maxScroll;
    private long lastFrame = System.nanoTime();
    // cached geometry from the last frame (used for input)
    private float bodyTop;
    private float bodyHeight;
    private final Animation openAnimation = new Animation(Easing.EASE_OUT_CUBIC, 350);
    private final Animation headerHover = new Animation(Easing.EASE_OUT_CUBIC, 150);

    public CategoryPanel(ModuleCategory category, float x, float y) {
        this.category = category;
        this.x = x;
        this.y = y;
        this.width = WIDTH;
        openAnimation.setValue(1);
        openAnimation.run(1);
        if (category == ModuleCategory.THEME) {
            for (Theme theme : Theme.values()) {
                themes.add(new ThemeComponent(theme));
            }
        }
    }

    public boolean isThemePanel() {
        return category == ModuleCategory.THEME;
    }

    @Override
    public void init() {
        modules.forEach(ModuleComponent::init);
        themes.forEach(ThemeComponent::init);
        super.init();
    }

    private float getContentHeight() {
        float h = BODY_PADDING * 2;
        if (isThemePanel()) {
            h += themes.size() * (THEME_ROW_HEIGHT + THEME_GAP) - (themes.isEmpty() ? 0 : THEME_GAP);
        } else {
            for (ModuleComponent module : modules) {
                h += module.getAnimatedHeight();
            }
        }
        return h;
    }

    /**
     * Max height the body may take before it starts scrolling.
     */
    private float getMaxBodyHeight() {
        float screenHeight = sr.getScaledHeight().floatValue();
        return Math.max(60, screenHeight - (y + HEADER_HEIGHT) - 8);
    }

    public void render(DrawContext ctx, int mouseX, int mouseY, float yOffset) {
        float guiAlpha = getClickGUI().getAlpha().getValue();
        // frame-rate independent smoothing for scroll
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - lastFrame) / 1.0E9F);
        lastFrame = now;
        if (dragging) {
            float nx = mouseX - dragOffsetX;
            float ny = mouseY - dragOffsetY;
            if (Math.abs(mouseX - pressX) > 2 || Math.abs(mouseY - pressY) > 2) dragMoved = true;
            if (dragMoved) {
                x = nx;
                y = ny;
                clampToScreen();
            }
        }
        float drawY = y + yOffset;
        openAnimation.run(expanded ? 1 : 0);
        float open = clamp01(openAnimation.getValue());
        float content = getContentHeight();
        float maxBody = getMaxBodyHeight();
        maxScroll = Math.max(0, content - maxBody);
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll));
        scroll += (scrollTarget - scroll) * (1 - (float) Math.exp(-dt * 16));
        if (Math.abs(scrollTarget - scroll) < 0.05F) scroll = scrollTarget;
        bodyTop = drawY + HEADER_HEIGHT;
        bodyHeight = Math.min(content, maxBody) * open;
        this.height = HEADER_HEIGHT + bodyHeight;
        Color first = ClientColors.getFirstColor();
        Color second = ClientColors.getSecondColor();
        Color font = ClientColors.getFontColor();
        Color bg = ClientColors.getBackgroundColor();
        Color outline = ClientColors.getSecondaryBackgroundColor();
        float radius = 5;
        float total = HEADER_HEIGHT + bodyHeight;
        // outline + background
        DrawHandler.drawRound(GuiMatrix.of(ctx), x - 0.75F, drawY - 0.75F, width + 1.5F, total + 1.5F, radius + 0.5F, alpha(outline, 200 * guiAlpha));
        DrawHandler.drawRound(GuiMatrix.of(ctx), x, drawY, width, total, radius, alpha(bg, 240 * guiAlpha));
        // header
        boolean hoveringHeader = isHovered(x, drawY, width, HEADER_HEIGHT, mouseX, mouseY);
        headerHover.run(hoveringHeader ? 1 : 0);
        float hover = clamp01(headerHover.getValue());
        DrawHandler.drawRound(GuiMatrix.of(ctx), x, drawY, width, HEADER_HEIGHT, radius, alpha(bg.brighter(), 255 * guiAlpha));
        if (bodyHeight > 1) {
            // square off the bottom corners of the header when the body is visible
            DrawHandler.drawRect(GuiMatrix.of(ctx), x, drawY + HEADER_HEIGHT - radius, width, radius, alpha(bg.brighter(), 255 * guiAlpha));
        }
        if (hover > 0.01F) {
            DrawHandler.drawRound(GuiMatrix.of(ctx), x, drawY, width, HEADER_HEIGHT, radius, alpha(font, 10 * hover * guiAlpha));
        }
        // accent line under the header, grows with the dropdown
        float lineW = (width - 12) * Math.max(0.25F, open);
        DrawHandler.horizontalGradient(GuiMatrix.of(ctx), x + width / 2.0F - lineW / 2.0F, drawY + HEADER_HEIGHT - 1, lineW, 1, alpha(first, 255 * guiAlpha), alpha(second, 255 * guiAlpha));
        if (guiAlpha > 0.05F) {
            // icon + title
            Fonts.ICON_16.drawString(GuiMatrix.of(ctx), category.getIcon().getCharacter(), x + 7, drawY + 8.5F, alpha(first, 255 * guiAlpha).getRGB());
            float titleX = x + 7 + Fonts.ICON_16.getStringWidth(category.getIcon().getCharacter()) + 5;
            Fonts.SEMI_15.drawString(GuiMatrix.of(ctx), category.getDisplayName(), titleX, drawY + 7.5F, alpha(font, 255 * guiAlpha).getRGB());
            // chevron-like indicator: plus that turns into a minus while open
            float size = 6;
            float cx = x + width - 9;
            float cy = drawY + HEADER_HEIGHT / 2.0F;
            Color indicator = alpha(font, (150 + 105 * hover) * guiAlpha);
            DrawHandler.drawRound(GuiMatrix.of(ctx), cx - size / 2.0F, cy - 0.5F, size, 1, 0.5F, indicator);
            float vertical = size * (1 - open);
            if (vertical > 0.2F) {
                DrawHandler.drawRound(GuiMatrix.of(ctx), cx - 0.5F, cy - vertical / 2.0F, 1, vertical, 0.5F, indicator);
            }
            // enabled / total counter
            if (!isThemePanel()) {
                long enabled = modules.stream().filter(m -> m.getModule().isEnabled()).count();
                String counter = enabled + "/" + modules.size();
                Fonts.SEMI_12.drawString(GuiMatrix.of(ctx), counter, cx - size / 2.0F - 5 - Fonts.SEMI_12.getStringWidth(counter), drawY + 8.5F, alpha(font, 110 * guiAlpha).getRGB());
            }
        }
        // body
        visibleThemes.clear();
        if (bodyHeight < 1) return;
        float clipTop = bodyTop;
        float clipBottom = bodyTop + bodyHeight;
        float cursor = bodyTop + BODY_PADDING - scroll;
        if (isThemePanel()) {
            for (ThemeComponent theme : themes) {
                float rowY = cursor;
                cursor += THEME_ROW_HEIGHT + THEME_GAP;
                if (rowY < clipTop - 0.5F || rowY + THEME_ROW_HEIGHT > clipBottom + 0.5F) continue;
                theme.render(ctx, x + 5, rowY, width - 10, THEME_ROW_HEIGHT, mouseX, mouseY);
                visibleThemes.add(theme);
            }
        } else {
            for (ModuleComponent module : modules) {
                float rowY = cursor;
                cursor += module.getAnimatedHeight();
                module.render(ctx, x, rowY, width, clipTop, clipBottom, mouseX, mouseY);
            }
        }
        // scrollbar
        if (maxScroll > 0.5F && open > 0.95F) {
            float trackH = bodyHeight - 6;
            float thumbH = Math.max(12, trackH * (bodyHeight / (bodyHeight + maxScroll)));
            float thumbY = bodyTop + 3 + (trackH - thumbH) * (scroll / maxScroll);
            DrawHandler.drawRound(GuiMatrix.of(ctx), x + width - 2.5F, thumbY, 1.5F, thumbH, 0.75F, alpha(first, 160 * guiAlpha));
        }
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return isHovered(x, y, width, HEADER_HEIGHT + bodyHeight, mouseX, mouseY);
    }

    /**
     * @return true if the click hit this panel
     */
    public boolean handleClick(double mouseX, double mouseY, int button) {
        if (isHovered(x, y, width, HEADER_HEIGHT, mouseX, mouseY)) {
            if (button == 0) {
                dragging = true;
                dragMoved = false;
                pressX = (float) mouseX;
                pressY = (float) mouseY;
                dragOffsetX = (float) mouseX - x;
                dragOffsetY = (float) mouseY - y;
            } else if (button == 1) {
                expanded = !expanded;
            }
            return true;
        }
        if (bodyHeight < 1 || !isHovered(x, bodyTop, width, bodyHeight, mouseX, mouseY)) return false;
        if (isThemePanel()) {
            for (ThemeComponent theme : visibleThemes) {
                if (isHovered(theme.getX(), theme.getY(), theme.getWidth(), theme.getHeight(), mouseX, mouseY)) {
                    theme.mouseClicked(mouseX, mouseY, button);
                    break;
                }
            }
        } else {
            for (ModuleComponent module : modules) {
                if (module.handleClick(mouseX, mouseY, button)) break;
            }
        }
        return true;
    }

    public void mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && dragging) {
            // a click without movement toggles the dropdown
            if (!dragMoved && isHovered(x, y, width, HEADER_HEIGHT, mouseX, mouseY)) {
                expanded = !expanded;
            }
            dragging = false;
            dragMoved = false;
        }
        modules.forEach(module -> module.mouseReleased(mouseX, mouseY, button));
    }

    public void scroll(double amount) {
        scrollTarget -= (float) amount * 24;
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll));
    }

    @Override
    public void keyPressed(int keyCode, int scanCode, int modifiers) {
        modules.forEach(module -> module.keyPressed(keyCode, scanCode, modifiers));
    }

    @Override
    public void charTyped(char codePoint, int modifiers) {
        modules.forEach(module -> module.charTyped(codePoint, modifiers));
    }

    public boolean isBinding() {
        return modules.stream().anyMatch(ModuleComponent::isBinding);
    }

    public void clampToScreen() {
        float sw = sr.getScaledWidth().floatValue();
        float sh = sr.getScaledHeight().floatValue();
        x = Math.max(2, Math.min(x, sw - width - 2));
        y = Math.max(2, Math.min(y, sh - HEADER_HEIGHT - 2));
    }

    private static float clamp01(float v) {
        return Math.max(0, Math.min(1, v));
    }

    private static Color alpha(Color c, float a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.max(0, Math.min(255, a)));
    }

    public ModuleCategory getCategory() {
        return this.category;
    }

    public List<ModuleComponent> getModules() {
        return this.modules;
    }

    public List<ThemeComponent> getThemes() {
        return this.themes;
    }

    public List<ThemeComponent> getVisibleThemes() {
        return this.visibleThemes;
    }

    public boolean isExpanded() {
        return this.expanded;
    }

    public boolean isDragging() {
        return this.dragging;
    }

    public boolean isDragMoved() {
        return this.dragMoved;
    }

    public float getDragOffsetX() {
        return this.dragOffsetX;
    }

    public float getDragOffsetY() {
        return this.dragOffsetY;
    }

    public float getPressX() {
        return this.pressX;
    }

    public float getPressY() {
        return this.pressY;
    }

    public float getScrollTarget() {
        return this.scrollTarget;
    }

    public float getScroll() {
        return this.scroll;
    }

    public float getMaxScroll() {
        return this.maxScroll;
    }

    public long getLastFrame() {
        return this.lastFrame;
    }

    public float getBodyTop() {
        return this.bodyTop;
    }

    public float getBodyHeight() {
        return this.bodyHeight;
    }

    public Animation getOpenAnimation() {
        return this.openAnimation;
    }

    public Animation getHeaderHover() {
        return this.headerHover;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    public void setDragging(boolean dragging) {
        this.dragging = dragging;
    }

    public void setDragMoved(boolean dragMoved) {
        this.dragMoved = dragMoved;
    }

    public void setDragOffsetX(float dragOffsetX) {
        this.dragOffsetX = dragOffsetX;
    }

    public void setDragOffsetY(float dragOffsetY) {
        this.dragOffsetY = dragOffsetY;
    }

    public void setPressX(float pressX) {
        this.pressX = pressX;
    }

    public void setPressY(float pressY) {
        this.pressY = pressY;
    }

    public void setScrollTarget(float scrollTarget) {
        this.scrollTarget = scrollTarget;
    }

    public void setScroll(float scroll) {
        this.scroll = scroll;
    }

    public void setMaxScroll(float maxScroll) {
        this.maxScroll = maxScroll;
    }

    public void setLastFrame(long lastFrame) {
        this.lastFrame = lastFrame;
    }

    public void setBodyTop(float bodyTop) {
        this.bodyTop = bodyTop;
    }

    public void setBodyHeight(float bodyHeight) {
        this.bodyHeight = bodyHeight;
    }
}
