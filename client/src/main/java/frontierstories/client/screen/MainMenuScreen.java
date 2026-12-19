package frontierstories.client.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import frontierstories.client.config.InterfaceSettings;
import frontierstories.client.config.SessionSettings;
import frontierstories.client.input.InputActions;
import frontierstories.client.input.InputService;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.window.FragmentWindow;
import frontierstories.client.ui.window.SaveWindow;
import frontierstories.common.simulation.GameState;
import frontierstories.client.ui.components.VersionLabel;
import frontierstories.client.ui.kit.UiSelector;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ConfirmationWindow;
import frontierstories.client.ui.window.ScenarioWindow;
import frontierstories.client.ui.window.settings.SettingsWindow;
import frontierstories.common.simulation.Scenario;

import java.io.IOException;
import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.text;

public final class MainMenuScreen extends Screen {
    private final UiStage stage;

    private final Consumer<FragmentWindow.FragmentFile> editor;

    private BitmapFont heading;

    private final InputMultiplexer input = new InputMultiplexer();

    private final InputService shortcuts;

    private InputProcessor previousInput;

    private SettingsWindow settings;

    private final SaveWindow.Actions saves;

    public MainMenuScreen(SessionSettings session, Consumer<Scenario> startGame,
                          Consumer<GameState> loadGame, Consumer<FragmentWindow.FragmentFile> editor, Texture texture) {
        this.editor = editor;
        stage = new UiStage(session);
        shortcuts = new InputService(session.controls());
        saves = new SaveWindow.Actions(stage, loadGame, null);
        stage.onRebuild(() -> {
            heading.dispose();
            settings = null;
            input.clear();
            build(startGame, texture, false);
            if (stage.wasOpen(SettingsWindow.class)) openSettings();
        });
        build(startGame, texture, true);
    }

    private void build(Consumer<Scenario> startGame, Texture texture, boolean animate) {
        heading = stage.theme().titleFont(text("menu.gameTitle"));
        var background = new Image(texture);
        background.setFillParent(true);
        background.setScaling(Scaling.fill);
        background.setTouchable(Touchable.disabled);
        stage.addActor(background);

        var theme = stage.theme();
        var quit = new ConfirmationWindow(stage, text("menu.confirmQuit"), text("menu.quit"), () -> Gdx.app.exit());
        var buttons = new Table();
        if (animate) {
            buttons.getColor().a = 0;
            buttons.addAction(Actions.fadeIn(0.3f, Interpolation.smooth));
        }
        buttons.pad(14);
        buttons.defaults().width(240).height(36).space(5);
        buttons.add(new UiButton(text("menu.newGame"), theme.primary, () ->
            new ScenarioWindow(stage, scenario -> Gdx.app.postRunnable(() -> startGame.accept(scenario))).open()
        )).height(42).row();
        buttons.add(new UiButton(text("menu.continue"), theme.primary, saves.continueAction())).row();
        buttons.add(new UiButton(text("menu.loadGame"), theme.primary, saves::openLoad)).row();
        buttons.add(new Divider(theme)).height(1).space(10).row();
        buttons.add(new UiButton(text("menu.settings"), theme.primary, this::openSettings)).row();
        var guide = new UiButton(text("menu.guide"), theme.primary, null);
        var links = new Table();
        buttons.add(links).height(com.badlogic.gdx.scenes.scene2d.ui.Value.prefHeight).row();
        var editorButton = new UiButton(text("menu.fragmentEditor"), theme.primary, () -> {
            if (stage.session().general().developerMode()) new FragmentWindow(stage, editor).open();
        });
        Runnable refresh = () -> {
            shortcuts.apply(stage.session().controls());
            links.clearChildren();
            links.add(guide).size(240, 36).row();
            if (stage.session().general().developerMode()) links.add(editorButton).size(240, 36).padTop(5);
            links.invalidateHierarchy();
        };
        stage.onSettingsChanged(refresh);
        refresh.run();
        buttons.add(new Divider(theme)).height(1).space(10).row();
        buttons.add(new UiButton(text("menu.quit"), theme.danger, quit::open));

        var layout = new Table();
        layout.pad(24, 40, 24, 40);
        var title = new UiLabel(text("menu.gameTitle"), new Label.LabelStyle(heading, theme.label.fontColor), Align.left);
        layout.add(title).colspan(2).left().padBottom(12).row();
        layout.add().expand();
        layout.add(buttons).right().row();
        var language = new UiSelector<>(theme, InterfaceSettings.LANGUAGES, stage.settings().language(),
            Localization::languageName);
        language.onChange(() -> Gdx.app.postRunnable(() -> {
            if (language.getStage() == stage) changeLanguage(language.value());
        }));
        layout.add(language).left().size(150, 34).padTop(12);
        layout.add(new VersionLabel(theme)).right().padTop(12);

        var scroll = new ScrollPane(layout, theme.scrollPane);
        scroll.setFillParent(true);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        scroll.setScrollingDisabled(true, false);
        stage.addActor(scroll);
        input.addProcessor(stage.bindingCapture());
        input.addProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (!stage.isMenuKey(keycode)) return false;
                if (!stage.closeTopModal()) quit.open();
                return true;
            }
        });
        input.addProcessor(stage);
        input.addProcessor(shortcuts);
    }

    private void changeLanguage(String language) {
        var session = stage.session();
        if (language.equals(session.ui().language())) return;
        var values = session.ui().values();
        values.put("language", language);
        try {
            session.apply(session.general(), new InterfaceSettings(values), session.graphics(), session.audio(),
                session.controls()).save();
        } catch (IOException error) {
            Gdx.app.error("MainMenuScreen", "Cannot save language", error);
        }
        stage.rebuild();
    }

    private void openSettings() {
        if (settings == null) settings = new SettingsWindow(stage);
        settings.open();
    }

    @Override
    public void show() {
        previousInput = Gdx.input.getInputProcessor();
        Gdx.input.setInputProcessor(input);
    }

    @Override
    public void hide() {
        shortcuts.reset();
        if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(previousInput);
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        if (width > 0 && height > 0) stage.resize(width, height);
    }

    @Override
    public void render(float delta) {
        shortcuts.beginFrame(Gdx.input);
        if (!stage.hasModal() && shortcuts.isJustPressed(InputActions.QUICK_LOAD)) saves.quickLoad();
        shortcuts.endFrame();
        super.render(delta);
        drawStage(stage, delta);
    }

    @Override
    public void dispose() {
        hide();
        stage.dispose();
        heading.dispose();
    }
}
