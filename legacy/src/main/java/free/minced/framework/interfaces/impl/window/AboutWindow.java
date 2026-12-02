package free.minced.framework.interfaces.impl.window;

import free.minced.compat.GuiMatrix;
import free.minced.framework.render.shaders.ShaderHandler;
import free.minced.compat.DrawContext;
import net.minecraft.util.Formatting;
import free.minced.Minced;
import free.minced.addition.ProfileHandler;
import free.minced.framework.interfaces.api.CustomElement;
import free.minced.framework.animation.normal.Animation;
import free.minced.framework.animation.normal.Easing;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.color.ClientColors;
import free.minced.framework.color.ColorHandler;
import free.minced.framework.font.CFontRenderer;
import free.minced.framework.font.Fonts;
import free.minced.framework.font.Icons;
import free.minced.systems.theme.PrimaryTheme;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author jbk
 * @since 15.01.2024
 */
public class AboutWindow extends CustomElement {
    private Animation alphaAnimation;
    private CFontRenderer largeFont;
    private CFontRenderer normalFont;
    private CFontRenderer smallFont;
    private CFontRenderer iconFont;
    private boolean hoveringCloseIcon;
    private List<StyleSelectorElement> styles;

    public AboutWindow(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    @Override
    public void init() {
        this.alphaAnimation = new Animation(Easing.LINEAR, 0);
        this.largeFont = Fonts.UNBOUNDED_BOLD28;
        this.normalFont = Fonts.SEMI_14;
        this.smallFont = Fonts.SEMI_14;
        this.iconFont = Fonts.ICON_16;
        // collecting themes
        styles = Arrays.stream(PrimaryTheme.values()).map(StyleSelectorElement::new).collect(Collectors.toList());
        styles.forEach(StyleSelectorElement::init);
        super.init();
    }

    @Override
    public void render(DrawContext DrawContext, int mouseX, int mouseY) {
        // обновляем анимации
        alphaAnimation.run(isDisplayingElement() ? 1 : 0);
        GuiMatrix.of(DrawContext).pushMatrix();
        // бекграунд
        DrawHandler.drawRound(GuiMatrix.of(DrawContext), x - 0.5F, y - 0.5F, width + 1, height + 1, 3, ClientColors.getSecondaryBackgroundColor().withAlpha((180 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()));
        if (getClickGUI().getAlpha().getValue() > 0.05F && getAlphaAnimation().getValue() > 0.05F) {
            DrawHandler.drawRound(GuiMatrix.of(DrawContext), x, y, width, height, 3, ClientColors.getBackgroundColor().withAlpha((180 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()));
        }
        // хеадер (бг)
        float headerHeight = 15;
        DrawHandler.drawRound(GuiMatrix.of(DrawContext), x, y, width, headerHeight, 3, ColorHandler.applyOpacity(ClientColors.getBackgroundColor().brighter(), 255 * alphaAnimation.getValue() * getClickGUI().getAlpha().getValue()));
        DrawHandler.drawRect(GuiMatrix.of(DrawContext), x, y + 13, width, 2, ColorHandler.applyOpacity(ClientColors.getBackgroundColor().brighter(), 255 * alphaAnimation.getValue() * getClickGUI().getAlpha().getValue()));
        // иконка хеадера
        float iconLeftMargin = 3;
        if (getClickGUI().getAlpha().getValue() > 0.05F && getAlphaAnimation().getValue() > 0.05F) {
            iconFont.drawString(GuiMatrix.of(DrawContext), Icons.SETTING.getCharacter(), x + iconLeftMargin, y + 6.5F, ColorHandler.applyOpacity(ClientColors.getFirstColor(), (255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
            // текст хеадера
            smallFont.drawString(GuiMatrix.of(DrawContext), String.format("About %s", Minced.NAME), x + iconFont.getStringWidth(Icons.SETTING.getCharacter()) + iconLeftMargin * 2, y + 5, ClientColors.getFontColor().withAlpha((255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
            // рендерим крестик
            float rightMargin = 5;
            iconFont.drawString(GuiMatrix.of(DrawContext), Icons.CLOSE.getCharacter(), x + width - iconFont.getStringWidth(Icons.CLOSE.getCharacter()) - rightMargin, y + 5 + 1, ClientColors.getFontColor().withAlpha((255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
            hoveringCloseIcon = isHovered(x + width - iconFont.getStringWidth(Icons.CLOSE.getCharacter()) - rightMargin, y + 5 + 1, iconFont.getStringWidth(Icons.CLOSE.getCharacter()), iconFont.getFontHeight(), mouseX, mouseY);
        }
        // рендерим название клиента
        float topMargin = 5;
        if (alphaAnimation.getValue() > 0.05 && getClickGUI().getAlpha().getValue() > 0.05) {
            largeFont.drawCenteredString(GuiMatrix.of(DrawContext), Minced.NAME, x + width / 2.0F, y + headerHeight + iconFont.getFontHeight() / 2.0F + 5, ClientColors.getFontColor().withAlpha((255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
            // разделитель
            float textBottomMargin = 2.5F;
            float separatorHeight = 1;
            DrawHandler.drawRect(GuiMatrix.of(DrawContext), x, y + topMargin + largeFont.getFontHeight() + textBottomMargin + headerHeight + 2.5F, width, separatorHeight, ClientColors.getFontColor().withAlpha(10 * (alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()));
            Formatting Formatting = Minced.getInstance().getThemeHandler().getPrimaryTheme().equals(PrimaryTheme.LIGHT) ? net.minecraft.util.Formatting.DARK_GRAY : net.minecraft.util.Formatting.GRAY;
            // инфа
            float leftMargin = 5;
            float separatorBottomMargin = 5;
            float infoY = y + 5 + topMargin + largeFont.getFontHeight() + textBottomMargin + separatorHeight + separatorBottomMargin + headerHeight;
            float gap = normalFont.getFontHeight() + 6.5F;
            normalFont.drawString(GuiMatrix.of(DrawContext), String.format("Valid until: %s", Formatting + ProfileHandler.getSubscribe()), x + leftMargin, infoY, ClientColors.getFontColor().withAlpha((255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
            normalFont.drawString(GuiMatrix.of(DrawContext), String.format("Username: %s", Formatting + ProfileHandler.getUsername()), x + leftMargin, infoY + gap, ClientColors.getFontColor().withAlpha((255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
            normalFont.drawString(GuiMatrix.of(DrawContext), String.format("Version: %s", Formatting + ProfileHandler.getVersion()), x + leftMargin, infoY + gap * 2, ClientColors.getFontColor().withAlpha((255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
            normalFont.drawString(GuiMatrix.of(DrawContext), String.format("Branch: %s", Formatting + ProfileHandler.getBuild()), x + leftMargin, infoY + gap * 3, ClientColors.getFontColor().withAlpha((255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
            // стили
            float styleY = y + topMargin + largeFont.getFontHeight() + textBottomMargin + separatorHeight + separatorBottomMargin + headerHeight + gap * 4;
            float rightMargin = 5;
            float styleX = x + width - rightMargin;
            normalFont.drawString(GuiMatrix.of(DrawContext), "Style", x + leftMargin, styleY + 6, ClientColors.getFontColor().withAlpha((255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
            float offset = 0;
            for (StyleSelectorElement styleSelectorElement : styles) {
                styleSelectorElement.render(DrawContext, styleX - styleSelectorElement.getWidth() - offset, styleY + 3, alphaAnimation.getValue());
                offset += styleSelectorElement.getWidth() + 5;
            }
            // copyright
            float bottomMargin = 5;
            float copyrightY = y + height - normalFont.getFontHeight() - bottomMargin - bottomMargin;
            DrawHandler.drawRect(GuiMatrix.of(DrawContext), x, copyrightY, width, separatorHeight, ClientColors.getFontColor().withAlpha(10 * (alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()));
            normalFont.drawCenteredString(GuiMatrix.of(DrawContext), Minced.NAME + " © " + Formatting + "2021-2024", x + width / 2.0F, copyrightY + bottomMargin + 1, ClientColors.getFontColor().withAlpha((255 * alphaAnimation.getValue()) * getClickGUI().getAlpha().getValue()).getRGB());
        }
        GuiMatrix.of(DrawContext).popMatrix();
        super.render(DrawContext, mouseX, mouseY);
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (hoveringCloseIcon && button == 0) {
            setDisplayingElement(false);
        }
        for (StyleSelectorElement element : styles) {
            element.mouseClicked(mouseX, mouseY, button);
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    public Animation getAlphaAnimation() {
        return this.alphaAnimation;
    }

    public CFontRenderer getLargeFont() {
        return this.largeFont;
    }

    public CFontRenderer getNormalFont() {
        return this.normalFont;
    }

    public CFontRenderer getSmallFont() {
        return this.smallFont;
    }

    public CFontRenderer getIconFont() {
        return this.iconFont;
    }

    public boolean isHoveringCloseIcon() {
        return this.hoveringCloseIcon;
    }

    public List<StyleSelectorElement> getStyles() {
        return this.styles;
    }
}
