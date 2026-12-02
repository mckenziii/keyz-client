package free.minced.framework.buttons.impl;

import lombok.Getter;
import net.minecraft.client.gui.GuiGraphics;
import free.minced.framework.buttons.ButtonElement;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.color.ClientColors;
import free.minced.framework.font.Fonts;
import free.minced.compat.GuiMatrix;
/**
 * @author jbk
 * @since 10.10.2023
 */
@Getter
public class TextButtonElement extends ButtonElement {

    private final String displayName;

    /**
     * конструктор
     *
     * @param x      координата кнопки по Х
     * @param y      координата кнопки по Y
     * @param width  ширина кнопки
     * @param height высота кнопки
     * @param action действие которое произойдет, когда кнопка будет нажата
     */
    public TextButtonElement(float x, float y, float width, float height, Runnable action, String displayName) {
        super(x, y, width, height, action);
        this.displayName = displayName;
    }

    @Override
    public void draw(GuiMatrix pPoseStack, int mouseX, int mouseY) {
        super.draw(pPoseStack, mouseX, mouseY);

        int alpha = (int) Math.max(155.0f, getHoverAnimation().getValue());

        // бекграунд
        DrawHandler.drawRound(pPoseStack, getX() - 0.5f, getY() - 0.5f, getWidth() + 1, getHeight() + 1, 3, ClientColors.getBackgroundColor().withAlpha(alpha));

     //   DrawUtility.drawRoundedGradientHorizontal(getX() - 0.5f, getY() - 0.5f, getWidth() + 1, getHeight()+ 1,3, ClientColors.getSecondColor().withAlpha(getHoverBGAnimation().getValue()),ClientColors.getFirstColor().withAlpha(getHoverBGAnimation().getValue()));

        DrawHandler.drawRound(pPoseStack, getX(), getY(), getWidth(), getHeight(), 3, ClientColors.getBrighterBackgroundColor().withAlpha(alpha));

        Fonts.SEMI_16.drawCenteredString(pPoseStack, displayName, getX() + getWidth() / 2f, getY() + 7.5f, ClientColors.getFontColor().withAlpha(alpha).getRGB());
    }

    public void draw(GuiGraphics context, int mouseX, int mouseY) {
        super.draw(GuiMatrix.of(context), mouseX, mouseY);

        int alpha = (int) Math.max(185.0f, getHoverAnimation().getValue());
        int borderColor = ClientColors.getBackgroundColor().withAlpha(alpha).getRGB();
        int fillColor = ClientColors.getBrighterBackgroundColor().withAlpha(alpha).getRGB();
        int textColor = ClientColors.getFontColor().withAlpha(255).getRGB();

        int x1 = Math.round(getX());
        int y1 = Math.round(getY());
        int x2 = Math.round(getX() + getWidth());
        int y2 = Math.round(getY() + getHeight());

        context.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, borderColor);
        context.fill(x1, y1, x2, y2, fillColor);
        free.minced.compat.GuiDraw.centeredText(context, mc.font, displayName, Math.round(getX() + getWidth() / 2f), Math.round(getY() + getHeight() / 2f - 4), textColor);
    }
}
