package free.minced.framework.screens;



import free.minced.framework.screens.elements.AltManagerElement;


import free.minced.framework.buttons.impl.TextButtonElement;
import free.minced.primary.IHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import free.minced.framework.animation.normal.Animation;
import free.minced.framework.animation.normal.Easing;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.color.ClientColors;
import free.minced.framework.font.Fonts;
import free.minced.Minced;


/**
 * @author tuskevich
 * @since 05.10.2023
 */
public class MainScreen extends Screen implements IHolder {

    public MainScreen() {
        super(Component.nullToEmpty("MainScreen"));
    }

    // анимации
    public static Animation initAnimation;
    private Animation yTranslateAnimation;

    // элементы
    public static AltManagerElement altManagerElement;
    // элементы
    private TextButtonElement singlePlayerButton, multiPlayerButton, settingsButton, exitButton;


    @Override
    protected void init() {

        float elementX = 10;
        float elementY = 7.5F;
        float elementWidth = 100;
        float elementHeight = 200;


        // анимации
        yTranslateAnimation = new Animation(Easing.EASE_IN_OUT_CUBIC, 400);
        initAnimation = new Animation(Easing.EASE_OUT_EXPO, 300);

        // кнопки
        float buttonWidth = 90;
        float buttonHeight = 20;
        float buttonSpacing = 5;
        float buttonY = sr.getScaledHeight().floatValue() / 2f - buttonHeight; // не делим на два потому что кнопки будут в два ряда
        float buttonX = sr.getScaledWidth().floatValue() / 2f - buttonWidth / 2f;

        this.singlePlayerButton = new TextButtonElement(buttonX, buttonY, buttonWidth, buttonHeight, () -> mc.setScreen(new SelectWorldScreen(this)), "Singleplayer");

        this.multiPlayerButton = new TextButtonElement(buttonX, buttonY + buttonHeight + buttonSpacing, buttonWidth, buttonHeight, () -> mc.setScreen(new JoinMultiplayerScreen(this)), "Multiplayer");

        this.settingsButton = new TextButtonElement(buttonX, buttonY + buttonSpacing * 2 + buttonHeight * 2, buttonWidth, buttonHeight, () -> altManagerElement.setDisplayingElement(true), "AltManager");

        this.exitButton = new TextButtonElement(buttonX, buttonY + buttonSpacing * 3 + buttonHeight * 3, buttonWidth, buttonHeight, () ->  mc.setScreen(new OptionsScreen(this, mc.options)), "Settings");

        // элементы
        float altManagerWidth = 200;
        float altManagerHeight = 150;
        altManagerElement = new AltManagerElement(sr.getScaledWidth().floatValue() / 2f - altManagerWidth / 2f, sr.getScaledHeight().floatValue() / 2f - altManagerHeight / 2f, altManagerWidth, altManagerHeight);
        altManagerElement.init();

        super.init();
    }


    @Override
    public void render(GuiGraphics pPoseStack, int pMouseX, int pMouseY, float pPartialTick) {
        // prevent rendering during splash overlay (GL context not ready)
        try {
            if (!free.minced.framework.render.RenderSystemCompat.isOnRenderThread()) {
                super.render(pPoseStack, pMouseX, pMouseY, pPartialTick);
                return;
            }
        } catch (Throwable ignored) {
            super.render(pPoseStack, pMouseX, pMouseY, pPartialTick);
            return;
        }

        // обновляем анимации
        initAnimation.setDuration(2500);
        initAnimation.run(1);
        yTranslateAnimation.run(altManagerElement.isDisplayingElement() ? 1 : 0);

        // бэкграунд - use DrawContext.fill() as fallback
        int bgColor = ClientColors.getBrighterBackgroundColor().getRGB();
        pPoseStack.fill(0, 0, width, height, bgColor);

        // затемняем бэкграунд
        pPoseStack.fill(0, 0, width, height, ClientColors.BLACK.withAlpha(75).getRGB());

        Fonts.UNBOUNDED_BOLD.drawCenteredString(pPoseStack.pose(), Minced.NAME, width / 2f, height / 2f - 30 - 15 / 2f, ClientColors.getFontColor().getRGB());

        // кнопки
        singlePlayerButton.draw(pPoseStack, pMouseX, pMouseY);
        multiPlayerButton.draw(pPoseStack, pMouseX, pMouseY);
        settingsButton.draw(pPoseStack, pMouseX, pMouseY);
        exitButton.draw(pPoseStack, pMouseX, pMouseY);

        altManagerElement.render(pPoseStack, pMouseX, pMouseY);

        // super.render(pPoseStack, pMouseX, pMouseY, pPartialTick);
    }


    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        altManagerElement.mouseClicked(mouseX, mouseY, button);

        // регистрируем нажатия по кнопкам
        if (!altManagerElement.isDisplayingElement()) {
            singlePlayerButton.mouseClicked(mouseX, mouseY, button);
            multiPlayerButton.mouseClicked(mouseX, mouseY, button);
            settingsButton.mouseClicked(mouseX, mouseY, button);
            exitButton.mouseClicked(mouseX, mouseY, button);
        }
        return super.mouseClicked(click, doubled);
    }

    @Override // шорткаты
    public boolean keyPressed(KeyEvent input) {
        int keyCode = input.key();
        int scanCode = input.scancode();
        int modifiers = input.modifiers();

        altManagerElement.keyPressed(keyCode, scanCode, modifiers);

        return super.keyPressed(input);
    }

    @Override // для того чтобы при нажатии ESCAPE анимации не сбрасывались
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        char codePoint = (char) input.codepoint();
        int modifiers = input.modifiers();
        altManagerElement.charTyped(codePoint, modifiers);
        return super.charTyped(input);
    }
}
