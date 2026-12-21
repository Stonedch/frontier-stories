package frontierstories.client;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.assets.loaders.resolvers.ClasspathFileHandleResolver;
import frontierstories.client.audio.AudioService;
import frontierstories.client.config.SessionSettings;
import frontierstories.client.config.UserSettings;
import frontierstories.client.presentation.systems.background.render.SpaceBackdrop;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.screen.LoadingScreen;
import frontierstories.client.screen.MainMenuScreen;
import frontierstories.client.screen.Screen;
import frontierstories.client.screen.SingleplayerScreen;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.Scenario;

import frontierstories.common.simulation.GameState;
import frontierstories.common.simulation.TileTemplate;
import frontierstories.common.simulation.WorldGenerator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public class FrontierStories extends com.badlogic.gdx.Game {
    private final Logger lifecycle = Logger.getAnonymousLogger();

    private final List<String> backgrounds = new ArrayList<>(List.of(
        "assets/backgrounds/background-00.png",
        "assets/backgrounds/background-01.png",
        "assets/backgrounds/background-02.png"
    ));

    private AssetManager assets;

    private Supplier<LoadingScreen> pending;

    private final AudioService audioService = new AudioService();

    private final SessionSettings.Display display;

    private final SessionSettings session;

    public FrontierStories(SessionSettings.Display display, UserSettings settings) {
        this.display = display;
        session = new SessionSettings(display, audioService, settings);
    }

    @Override
    public void create() {
        lifecycle.setUseParentHandlers(false);
        lifecycle.setLevel(Level.INFO);
        try {
            Files.createDirectories(Path.of(System.getProperty("user.home"), ".frontier-stories", "logs"));
            var file = new FileHandler("%h/.frontier-stories/logs/game.log", true);
            file.setFormatter(new Formatter() {
                @Override
                public String format(LogRecord record) {
                    return "%1$tF %1$tT [%2$s] %3$s%n".formatted(record.getMillis(), record.getLevel(), formatMessage(record));
                }
            });
            lifecycle.addHandler(file);
            lifecycle.info("Application started");
        } catch (IOException error) {
            Gdx.app.error("FrontierStories", "Could not open game log", error);
        }
        try {
            TileTemplate.installDefaults();
        } catch (IOException error) {
            Gdx.app.error("FrontierStories", "Could not install default templates", error);
        }
        assets = new AssetManager(new ClasspathFileHandleResolver());
        Collections.shuffle(backgrounds);
        audioService.apply(session.audio());
        showMainMenu();
    }

    public void showMainMenu() {
        String background = backgrounds.getFirst();
        load(background, LoadingScreen.Target.MENU, manager ->
            () -> new MainMenuScreen(session, this::showSingleplayer, this::showSingleplayer,
                manager.get(background, Texture.class)));
    }

    public void showSingleplayer(Scenario scenario) {
        openSingleplayer(prototypes -> {
            var state = new GameState();
            scenario.start(prototypes, state.entities, state.roster);
            WorldGenerator.generate(state, prototypes, 0);
            return state;
        });
    }

    private void showSingleplayer(GameState state) {
        openSingleplayer(prototypes -> state);
    }

    private void openSingleplayer(Function<PrototypeRegistry, GameState> createState) {
        openWorld((backdrop, sprites, prototypes) -> new SingleplayerScreen(session, audioService, this::showMainMenu,
            backdrop, sprites, prototypes, createState.apply(prototypes), this::showSingleplayer));
    }

    private interface WorldFactory {
        Screen create(SpaceBackdrop backdrop, SpriteRegistry sprites, PrototypeRegistry prototypes);
    }

    private void openWorld(WorldFactory factory) {
        String background = backgrounds.getFirst();
        load(background, LoadingScreen.Target.GAME, manager -> {
            var prototypes = PrototypeRegistry.load();
            var backdrop = SpaceBackdrop.queue(manager);
            var sprites = SpriteRegistry.queue(manager, prototypes);
            return () -> {
                manager.unload(background);
                return factory.create(backdrop.get(), sprites.get(), prototypes);
            };
        });
    }

    private void load(String background, LoadingScreen.Target target, Function<AssetManager, Supplier<Screen>> queue) {
        if (pending != null || getScreen() instanceof LoadingScreen) return;
        Supplier<LoadingScreen> loading = () -> new LoadingScreen(session, target, background, assets, queue, this::showScreen);
        if (getScreen() == null) showScreen(loading.get());
        else pending = loading;
        Collections.rotate(backgrounds, -1);
    }

    @Override
    public void render() {
        display.beginFrame();
        try {
            super.render();
        } finally {
            display.endFrame();
        }
        if (pending != null) {
            var loading = pending.get();
            pending = null;
            loading.capturePreviousFrame();
            showScreen(loading);
        }
    }

    public void showScreen(Screen next) {
        Objects.requireNonNull(next, "next");
        var previous = getScreen();
        if (previous == next) {
            return;
        }
        if (previous != null) {
            setScreen(null);
            previous.dispose();
        }
        setScreen(next);
    }

    @Override
    public void dispose() {
        lifecycle.info("Application closing");
        for (var handler : lifecycle.getHandlers()) {
            lifecycle.removeHandler(handler);
            handler.close();
        }
        var current = getScreen();
        try {
            if (current != null) {
                setScreen(null);
                current.dispose();
            }
        } finally {
            if (assets != null) assets.dispose();
            audioService.dispose();
            display.dispose();
        }
    }
}
