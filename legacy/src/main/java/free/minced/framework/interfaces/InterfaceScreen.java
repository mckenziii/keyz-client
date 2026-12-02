package free.minced.framework.interfaces;

import net.minecraft.text.LiteralText;
import free.minced.compat.GuiMatrix;
import free.minced.Minced;
import free.minced.framework.animation.normal.Animation;
import free.minced.framework.animation.normal.Easing;
import free.minced.framework.color.ClientColors;
import free.minced.framework.font.Fonts;
import free.minced.framework.interfaces.impl.module.ModuleComponent;
import free.minced.framework.interfaces.impl.panel.CategoryPanel;
import free.minced.framework.interfaces.impl.window.AboutWindow;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.render.GuiHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleManager;
import free.minced.modules.impl.display.ClickGUI;
import free.minced.primary.IHolder;
import free.minced.compat.DrawContext;
import free.minced.compat.ModernScreen;
import net.minecraft.text.Text;
import free.minced.compat.GLFW;
import java.awt.*;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Dropdown style ClickGUI: one draggable panel per category, every panel
 * expands / collapses smoothly and modules open their settings inline.
 */
public class InterfaceScreen extends ModernScreen implements IHolder {
    public int dWheel;
    private ClickGUI clickGUIModule;
    private Animation alpha;
    private AboutWindow aboutWindow;
    private final ConcurrentLinkedQueue<ModuleComponent> moduleList = new ConcurrentLinkedQueue<>();
    /**
     * Panels in draw order, the last one is on top.
     */
    private final List<CategoryPanel> panels = new ArrayList<>();
    private boolean closing;
    // title chip at the top of the screen
    private float titleX;
    private float titleY;
    private float titleWidth;
    private float titleHeight;
    private final Animation titleHover = new Animation(Easing.EASE_OUT_CUBIC, 150);

    public InterfaceScreen() {
        super(new LiteralText("ClickScreen"));
    }

    @Override
    public void init() {
        this.clickGUIModule = Minced.getInstance().getModuleHandler().get(ClickGUI.class);
        if (moduleList.isEmpty()) {
            rebuildModules();
        }
        if (panels.isEmpty()) {
            buildPanels();
        }
        for (CategoryPanel panel : panels) {
            panel.init();
            panel.clampToScreen();
        }
        this.alpha = new Animation(Easing.EASE_OUT_CUBIC, 200);
        closing = false;
        titleHeight = 16;
        titleY = 6;
        float windowWidth = 125;
        float windowHeight = 155;
        aboutWindow = new AboutWindow(sr.getScaledWidth().floatValue() / 2.0F - windowWidth / 2.0F, titleY + titleHeight + 6, windowWidth, windowHeight);
        aboutWindow.init();
        super.init();
    }

    private void buildPanels() {
        panels.clear();
        float screenWidth = sr.getScaledWidth().floatValue();
        float gap = 8;
        float panelWidth = CategoryPanel.WIDTH;
        // Base Finding / Donut only get a panel when BseFndr's modules are there (not on Forge/NeoForge)
        ModuleCategory[] categories = java.util.Arrays.stream(ModuleCategory.values()).filter(category -> (category != ModuleCategory.BASE_FINDING && category != ModuleCategory.DONUT) || moduleList.stream().anyMatch(component -> component.getModule().getModuleCategory() == category)).toArray(ModuleCategory[]::new);
        int columns = Math.max(1, Math.min(categories.length, (int) ((screenWidth - 20 + gap) / (panelWidth + gap))));
        float rowWidth = columns * panelWidth + (columns - 1) * gap;
        float startX = (screenWidth - rowWidth) / 2.0F;
        float startY = 32;
        for (int i = 0; i < categories.length; i++) {
            int column = i % columns;
            int row = i / columns;
            CategoryPanel panel = new CategoryPanel(categories[i], startX + column * (panelWidth + gap), startY + row * (CategoryPanel.HEADER_HEIGHT + 150));
            for (ModuleComponent component : moduleList) {
                if (component.getModule().getModuleCategory() == categories[i]) {
                    panel.getModules().add(component);
                }
            }
            panels.add(panel);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float partialTick) {
        alpha.run(closing ? 0 : 1);
        float a = Math.max(0, Math.min(1, alpha.getValue()));
        GuiMatrix.of(ctx).pushMatrix();
        // slight dim behind the gui
        DrawHandler.drawRect(GuiMatrix.of(ctx), 0, 0, sr.getScaledWidth().floatValue(), sr.getScaledHeight().floatValue(), new Color(0, 0, 0, (int) (90 * a)));
        renderTitle(ctx, mouseX, mouseY, a);
        // panels slide down slightly while fading in
        float slide = (1 - a) * -8;
        for (CategoryPanel panel : panels) {
            panel.render(ctx, mouseX, mouseY, slide);
        }
        aboutWindow.render(ctx, mouseX, mouseY);
        GuiMatrix.of(ctx).popMatrix();
        if (closing && alpha.getValue() < 0.05) {
            mc.setScreen(null);
        }
    }

    private void renderTitle(DrawContext ctx, int mouseX, int mouseY, float a) {
        String name = Minced.NAME;
        String hint = "LMB toggle  •  RMB settings  •  MMB bind";
        float nameWidth = Fonts.SEMI_15.getStringWidth(name);
        float hintWidth = Fonts.SEMI_12.getStringWidth(hint);
        float logoSize = 11;
        titleWidth = 6 + logoSize + 5 + nameWidth + 8 + 1 + 8 + hintWidth + 8;
        titleX = sr.getScaledWidth().floatValue() / 2.0F - titleWidth / 2.0F;
        boolean hovering = GuiHandler.isHovered(titleX, titleY, titleWidth, titleHeight, mouseX, mouseY);
        titleHover.run(hovering ? 1 : 0);
        float hover = Math.max(0, Math.min(1, titleHover.getValue()));
        Color bg = ClientColors.getBackgroundColor();
        Color font = ClientColors.getFontColor();
        DrawHandler.drawRound(GuiMatrix.of(ctx), titleX - 0.75F, titleY - 0.75F, titleWidth + 1.5F, titleHeight + 1.5F, 5.5F, withAlpha(ClientColors.getSecondaryBackgroundColor(), 200 * a));
        DrawHandler.drawRound(GuiMatrix.of(ctx), titleX, titleY, titleWidth, titleHeight, 5, withAlpha(bg, 240 * a));
        if (hover > 0.01F) {
            DrawHandler.drawRound(GuiMatrix.of(ctx), titleX, titleY, titleWidth, titleHeight, 5, withAlpha(font, 10 * hover * a));
        }
        if (a > 0.05F) {
            try {
                free.minced.framework.render2.Render2D.texture(free.minced.systems.SharedClass.LOGO_LOCATION, titleX + 6, titleY + (titleHeight - logoSize) / 2.0F, logoSize, logoSize, 1.0F, logoSize / 2.0F, new Color(255, 255, 255, (int) (255 * a)).getRGB());
            } catch (RuntimeException ignored) {
            }
            // logo is purely decorative
            float textX = titleX + 6 + logoSize + 5;
            Fonts.SEMI_15.drawGradientString(GuiMatrix.of(ctx), name, textX, titleY + 5.5F, 10);
            float sepX = textX + nameWidth + 8;
            DrawHandler.drawRect(GuiMatrix.of(ctx), sepX, titleY + 4, 1, titleHeight - 8, withAlpha(font, 40 * a));
            Fonts.SEMI_12.drawString(GuiMatrix.of(ctx), hint, sepX + 9, titleY + 6.5F, withAlpha(font, 120 * a).getRGB());
        }
    }

    // Input: 1.21.9+ hands screens event objects, older versions raw numbers. The //? wrappers below pass
    // either to the same click / release / key / typed methods.
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return click(mx, my, button) || super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        release(mx, my, button);
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        key(keyCode, scanCode, modifiers);
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        typed(chr, modifiers);
        return super.charTyped(chr, modifiers);
    }

    private boolean click(double mx, double my, int button) {
        // about window sits on top of everything
        if (aboutWindow.isDisplayingElement()) {
            aboutWindow.mouseClicked(mx, my, button);
            if (GuiHandler.isHovered(aboutWindow.getX(), aboutWindow.getY(), aboutWindow.getWidth(), aboutWindow.getHeight(), mx, my)) {
                return true;
            }
        }
        if (GuiHandler.isHovered(titleX, titleY, titleWidth, titleHeight, mx, my) && button == 0) {
            aboutWindow.setDisplayingElement(!aboutWindow.isDisplayingElement());
            return true;
        }
        // topmost panel first, the clicked one is brought to the front
        for (int i = panels.size() - 1; i >= 0; i--) {
            CategoryPanel panel = panels.get(i);
            if (panel.handleClick(mx, my, button)) {
                panels.remove(i);
                panels.add(panel);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
        dWheel = (int) verticalAmount;
        for (int i = panels.size() - 1; i >= 0; i--) {
            CategoryPanel panel = panels.get(i);
            if (panel.isMouseOver(mouseX, mouseY)) {
                panel.scroll(verticalAmount);
                break;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, verticalAmount);
    }

    private void release(double mx, double my, int button) {
        for (CategoryPanel panel : panels) {
            panel.mouseReleased(mx, my, button);
        }
    }

    private void key(int keyCode, int scanCode, int modifiers) {
        boolean binding = panels.stream().anyMatch(CategoryPanel::isBinding);
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && !binding) {
            closing = true;
        }
        for (CategoryPanel panel : panels) {
            panel.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    private void typed(char chr, int modifiers) {
        for (CategoryPanel panel : panels) {
            panel.charTyped(chr, modifiers);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // (before 1.20.2 screens drew their own background, so there's nothing to switch off)
    public void rebuildModules() {
        moduleList.clear();
        List<Module> sortedModules = new ArrayList<>(ModuleManager.modules);
        sortedModules.sort((o1, o2) -> Collator.getInstance().compare(o1.getName(), o2.getName()));
        sortedModules.forEach(module -> moduleList.add(new ModuleComponent(module)));
        // panels hold references to the old components, rebuild them as well
        panels.clear();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private static Color withAlpha(Color c, float a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.max(0, Math.min(255, a)));
    }

    public int getDWheel() {
        return this.dWheel;
    }

    public ClickGUI getClickGUIModule() {
        return this.clickGUIModule;
    }

    public Animation getAlpha() {
        return this.alpha;
    }

    public AboutWindow getAboutWindow() {
        return this.aboutWindow;
    }

    public ConcurrentLinkedQueue<ModuleComponent> getModuleList() {
        return this.moduleList;
    }

    /**
     * Panels in draw order, the last one is on top.
     */
    public List<CategoryPanel> getPanels() {
        return this.panels;
    }

    public boolean isClosing() {
        return this.closing;
    }

    public float getTitleX() {
        return this.titleX;
    }

    public float getTitleY() {
        return this.titleY;
    }

    public float getTitleWidth() {
        return this.titleWidth;
    }

    public float getTitleHeight() {
        return this.titleHeight;
    }

    public Animation getTitleHover() {
        return this.titleHover;
    }

    public void setDWheel(int dWheel) {
        this.dWheel = dWheel;
    }

    public void setClickGUIModule(ClickGUI clickGUIModule) {
        this.clickGUIModule = clickGUIModule;
    }

    public void setAlpha(Animation alpha) {
        this.alpha = alpha;
    }

    public void setAboutWindow(AboutWindow aboutWindow) {
        this.aboutWindow = aboutWindow;
    }

    public void setClosing(boolean closing) {
        this.closing = closing;
    }

    public void setTitleX(float titleX) {
        this.titleX = titleX;
    }

    public void setTitleY(float titleY) {
        this.titleY = titleY;
    }

    public void setTitleWidth(float titleWidth) {
        this.titleWidth = titleWidth;
    }

    public void setTitleHeight(float titleHeight) {
        this.titleHeight = titleHeight;
    }
}
