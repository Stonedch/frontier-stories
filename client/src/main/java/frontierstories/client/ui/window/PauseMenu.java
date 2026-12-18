package frontierstories.client.ui.window;

import com.badlogic.gdx.Gdx;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.window.ConfirmationWindow;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.client.ui.window.settings.SettingsWindow;

import static frontierstories.client.localization.Localization.text;

public final class PauseMenu extends ModalWindow {
    private SettingsWindow settings;

    public PauseMenu(UiStage stage, Runnable returnToMenu, SaveWindow.Actions saves) {
        super(stage, 270, text("menu.title"));
        var theme = stage.theme();
        var quit = new ConfirmationWindow(stage, text("menu.confirmQuit"), text("menu.quit"), () -> Gdx.app.exit());
        content.defaults().growX().height(38).spaceBottom(5);
        content.add(new UiButton(text("menu.continue"), theme.primary, this::requestClose)).row();
        content.add(new UiButton(text("menu.quickSave"), theme.primary, saves::quickSave)).row();
        content.add(new UiButton(text("menu.quickLoad"), theme.primary, saves::quickLoad)).row();
        content.add(new UiButton(text("menu.saveGame"), theme.primary, saves::openSave)).row();
        content.add(new UiButton(text("menu.loadGame"), theme.primary, saves::openLoad)).row();
        divider();
        content.add(new UiButton(text("menu.settings"), theme.primary, this::openSettings)).row();
        disabled(text("menu.guide"));
        divider();
        var leave = new ConfirmationWindow(stage, text("menu.confirmReturn"), text("menu.mainMenu"),
            () -> Gdx.app.postRunnable(returnToMenu));
        content.add(new UiButton(text("menu.mainMenu"), theme.primary, leave::open)).row();
        content.add(new UiButton(text("menu.quit"), theme.danger, quit::open));
    }

    public void openSettings() {
        if (settings == null) settings = new SettingsWindow(stage);
        settings.open();
    }

    private void disabled(String text) {
        content.add(new UiButton(text, stage.theme().primary, null)).row();
    }

    private void divider() {
        content.add(new Divider(stage.theme())).height(1).spaceTop(10).spaceBottom(10).row();
    }
}
