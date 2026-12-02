package free.minced.framework.screens;

import free.minced.compat.GuiMatrix;


import free.minced.framework.screens.elements.AltManagerElement;


import free.minced.framework.buttons.impl.TextButtonElement;
import free.minced.primary.IHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
//? if >=1.21.9 {
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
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

        this.exitButton = new TextButtonElement(buttonX, buttonY + buttonSpacing * 3 + buttonHeight * 3, buttonWidth, buttonHeight, () ->  mc.setScreen(free.minced.compat.Compat.optionsScreen(this)), "Settings");

        // элементы
        float altManagerWidth = 200;
        float altManagerHeight = 150;
        altManagerElement = new AltManagerElement(sr.getScaledWidth().floatValue() / 2f - altManagerWidth / 2f, sr.getScaledHeight().floatValue() / 2f - altManagerHeight / 2f, altManagerWidth, altManagerHeight);
        altManagerElement.init();

        super.init();
    }


    @Override
    //? if >=26.1 {
    /*public void extractRenderState(GuiGraphics pPoseStack, int pMouseX, int pMouseY, float pPartialTick) {
    *///?} else
    public void render(GuiGraphics pPoseStack, int pMouseX, int pMouseY, float pPartialTick) {
        // prevent rendering during splash overlay (GL context not ready)
        try {
            if (!free.minced.framework.render.RenderSystemCompat.isOnRenderThread()) {
                //? if >=26.1 {
                /*super.extractRenderState(pPoseStack, pMouseX, pMouseY, pPartialTick);
                *///?} else
                super.render(pPoseStack, pMouseX, pMouseY, pPartialTick);
                return;
            }
        } catch (Throwable ignored) {
            //? if >=26.1 {
            /*super.extractRenderState(pPoseStack, pMouseX, pMouseY, pPartialTick);
            *///?} else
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

        Fonts.UNBOUNDED_BOLD.drawCenteredString(GuiMatrix.of(pPoseStack), Minced.NAME, width / 2f, height / 2f - 30 - 15 / 2f, ClientColors.getFontColor().getRGB());

        // кнопки
        singlePlayerButton.draw(pPoseStack, pMouseX, pMouseY);
        multiPlayerButton.draw(pPoseStack, pMouseX, pMouseY);
        settingsButton.draw(pPoseStack, pMouseX, pMouseY);
        exitButton.draw(pPoseStack, pMouseX, pMouseY);

        altManagerElement.render(pPoseStack, pMouseX, pMouseY);

        // super.render(pPoseStack, pMouseX, pMouseY, pPartialTick);
    }


    // Input: 1.21.9+ hands screens event objects, older versions raw numbers; both go to click / key / typed.
    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        click(click.x(), click.y(), free.minced.compat.Keys.mouseFromGame(click.button()));
        return super.mouseClicked(click, doubled);
    }

    @Override // шорткаты
    public boolean keyPressed(KeyEvent input) {
        altManagerElement.keyPressed(free.minced.compat.Keys.fromGame(input.key()), free.minced.compat.Compat.scancode(input), free.minced.compat.Keys.modsFromGame(input.modifiers()));
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        altManagerElement.charTyped((char) input.codepoint(), free.minced.compat.Keys.modsFromGame(free.minced.compat.Compat.modifiers(input)));
        return super.charTyped(input);
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        click(mouseX, mouseY, button);
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override // шорткаты
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        altManagerElement.keyPressed(keyCode, scanCode, modifiers);
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        altManagerElement.charTyped(codePoint, modifiers);
        return super.charTyped(codePoint, modifiers);
    }
    *///?}

    private void click(double mouseX, double mouseY, int button) {
        altManagerElement.mouseClicked(mouseX, mouseY, button);

        // регистрируем нажатия по кнопкам
        if (!altManagerElement.isDisplayingElement()) {
            singlePlayerButton.mouseClicked(mouseX, mouseY, button);
            multiPlayerButton.mouseClicked(mouseX, mouseY, button);
            settingsButton.mouseClicked(mouseX, mouseY, button);
            exitButton.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Override // для того чтобы при нажатии ESCAPE анимации не сбрасывались
    public boolean shouldCloseOnEsc() {
        return true;
    }

}
