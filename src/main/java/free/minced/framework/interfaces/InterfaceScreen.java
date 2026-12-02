package free.minced.framework.interfaces;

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
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.awt.*;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;


/**
 * Dropdown style ClickGUI: one draggable panel per category, every panel
 * expands / collapses smoothly and modules open their settings inline.
 */
@Getter @Setter
public class InterfaceScreen extends Screen implements IHolder {

    public int dWheel;

    private ClickGUI clickGUIModule;

    private Animation alpha;

    private AboutWindow aboutWindow;

    private final ConcurrentLinkedQueue<ModuleComponent> moduleList = new ConcurrentLinkedQueue<>();

    /** Panels in draw order, the last one is on top. */
    private final List<CategoryPanel> panels = new ArrayList<>();

    private boolean closing;

    // title chip at the top of the screen
    private float titleX, titleY, titleWidth, titleHeight;
    private final Animation titleHover = new Animation(Easing.EASE_OUT_CUBIC, 150);

    public InterfaceScreen() {
        super(Component.nullToEmpty("ClickScreen"));
    }

    @Override
    protected void init() {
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
        aboutWindow = new AboutWindow(sr.getScaledWidth().floatValue() / 2f - windowWidth / 2f, titleY + titleHeight + 6, windowWidth, windowHeight);
        aboutWindow.init();

        super.init();
    }

    private void buildPanels() {
        panels.clear();

        float screenWidth = sr.getScaledWidth().floatValue();
        float gap = 8;
        float panelWidth = CategoryPanel.WIDTH;
        // Base Finding / Donut only get a panel when BseFndr's modules are there (not on Forge/NeoForge)
        ModuleCategory[] categories = java.util.Arrays.stream(ModuleCategory.values())
                .filter(category -> (category != ModuleCategory.BASE_FINDING && category != ModuleCategory.DONUT)
                        || moduleList.stream().anyMatch(component -> component.getModule().getModuleCategory() == category))
                .toArray(ModuleCategory[]::new);

        int columns = Math.max(1, Math.min(categories.length, (int) ((screenWidth - 20 + gap) / (panelWidth + gap))));
        float rowWidth = columns * panelWidth + (columns - 1) * gap;
        float startX = (screenWidth - rowWidth) / 2f;
        float startY = 32;

        for (int i = 0; i < categories.length; i++) {
            int column = i % columns;
            int row = i / columns;
            CategoryPanel panel = new CategoryPanel(categories[i],
                    startX + column * (panelWidth + gap),
                    startY + row * (CategoryPanel.HEADER_HEIGHT + 150));

            for (ModuleComponent component : moduleList) {
                if (component.getModule().getModuleCategory() == categories[i]) {
                    panel.getModules().add(component);
                }
            }
            panels.add(panel);
        }
    }

    @Override
    //? if >=26.1 {
    /*public void extractRenderState(GuiGraphics ctx, int mouseX, int mouseY, float partialTick) {
    *///?} else
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float partialTick) {
        alpha.run(closing ? 0 : 1);
        float a = Math.max(0, Math.min(1, alpha.getValue()));

        GuiMatrix.of(ctx).pushMatrix();

        // slight dim behind the gui
        DrawHandler.drawRect(GuiMatrix.of(ctx), 0, 0, sr.getScaledWidth().floatValue(), sr.getScaledHeight().floatValue(),
                new Color(0, 0, 0, (int) (90 * a)));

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

    private void renderTitle(GuiGraphics ctx, int mouseX, int mouseY, float a) {
        String name = Minced.NAME;
        String hint = "LMB toggle  •  RMB settings  •  MMB bind";

        float nameWidth = Fonts.SEMI_15.getStringWidth(name);
        float hintWidth = Fonts.SEMI_12.getStringWidth(hint);
        float logoSize = 11;
        titleWidth = 6 + logoSize + 5 + nameWidth + 8 + 1 + 8 + hintWidth + 8;
        titleX = sr.getScaledWidth().floatValue() / 2f - titleWidth / 2f;

        boolean hovering = GuiHandler.isHovered(titleX, titleY, titleWidth, titleHeight, mouseX, mouseY);
        titleHover.run(hovering ? 1 : 0);
        float hover = Math.max(0, Math.min(1, titleHover.getValue()));

        Color bg = ClientColors.getBackgroundColor();
        Color font = ClientColors.getFontColor();

        DrawHandler.drawRound(GuiMatrix.of(ctx), titleX - 0.75f, titleY - 0.75f, titleWidth + 1.5f, titleHeight + 1.5f, 5.5f,
                withAlpha(ClientColors.getSecondaryBackgroundColor(), 200 * a));
        DrawHandler.drawRound(GuiMatrix.of(ctx), titleX, titleY, titleWidth, titleHeight, 5,
                withAlpha(bg, 240 * a));
        if (hover > 0.01f) {
            DrawHandler.drawRound(GuiMatrix.of(ctx), titleX, titleY, titleWidth, titleHeight, 5, withAlpha(font, 10 * hover * a));
        }

        if (a > 0.05f) {
            try {
                free.minced.framework.render2.Render2D.texture(free.minced.systems.SharedClass.LOGO_LOCATION,
                        titleX + 6, titleY + (titleHeight - logoSize) / 2f, logoSize, logoSize, 1.0f, logoSize / 2f,
                        new Color(255, 255, 255, (int) (255 * a)).getRGB());
            } catch (RuntimeException ignored) {
                // logo is purely decorative
            }
            float textX = titleX + 6 + logoSize + 5;
            Fonts.SEMI_15.drawGradientString(GuiMatrix.of(ctx), name, textX, titleY + 5.5f, 10);
            float sepX = textX + nameWidth + 8;
            DrawHandler.drawRect(GuiMatrix.of(ctx), sepX, titleY + 4, 1, titleHeight - 8, withAlpha(font, 40 * a));
            Fonts.SEMI_12.drawString(GuiMatrix.of(ctx), hint, sepX + 9, titleY + 6.5f, withAlpha(font, 120 * a).getRGB());
        }
    }

    // Input: 1.21.9+ hands screens event objects, older versions raw numbers. The //? wrappers below pass
    // either to the same click / release / key / typed methods.
    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        return click(click.x(), click.y(), free.minced.compat.Keys.mouseFromGame(click.button())) || super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        release(click.x(), click.y(), free.minced.compat.Keys.mouseFromGame(click.button()));
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        key(free.minced.compat.Keys.fromGame(input.key()), free.minced.compat.Compat.scancode(input), free.minced.compat.Keys.modsFromGame(input.modifiers()));
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        typed((char) input.codepoint(), free.minced.compat.Keys.modsFromGame(free.minced.compat.Compat.modifiers(input)));
        return super.charTyped(input);
    }
    //?} else {
    /*@Override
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
    *///?}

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
    //? if >=1.20.2 {
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
    //?} else
    /*public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {*/
        dWheel = (int) verticalAmount;

        for (int i = panels.size() - 1; i >= 0; i--) {
            CategoryPanel panel = panels.get(i);
            if (panel.isMouseOver(mouseX, mouseY)) {
                panel.scroll(verticalAmount);
                break;
            }
        }
        //? if >=1.20.2 {
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        //?} else
        /*return super.mouseScrolled(mouseX, mouseY, verticalAmount);*/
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
    public boolean isPauseScreen() {
        return false;
    }

    // (before 1.20.2 screens drew their own background, so there's nothing to switch off)
    //? if >=1.20.2 {
    @Override
    //? if >=26.1 {
    /*public void extractBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
    *///?} else
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        // menu background blur disabled, a light dim is drawn in render()
    }

    @Override
    //? if >=26.1 {
    /*public void extractTransparentBackground(GuiGraphics context) {
    *///?} else
    public void renderTransparentBackground(GuiGraphics context) {
        // in-game background disabled
    }
    //?}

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
}
