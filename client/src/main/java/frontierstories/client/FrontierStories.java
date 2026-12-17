package frontierstories.client;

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
import frontierstories.client.screen.FragmentEditorScreen;
import frontierstories.client.ui.window.FragmentWindow;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.Scenario;

import frontierstories.common.simulation.GameState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

public class FrontierStories extends com.badlogic.gdx.Game {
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
        assets = new AssetManager(new ClasspathFileHandleResolver());
        Collections.shuffle(backgrounds);
        audioService.apply(session.audio());
        showMainMenu();
    }

    public void showMainMenu() {
        String background = backgrounds.getFirst();
        load(background, LoadingScreen.Target.MENU, manager ->
            () -> new MainMenuScreen(session, this::showSingleplayer, this::showSingleplayer,
                this::showFragmentEditor, manager.get(background, Texture.class)));
    }

    private void showFragmentEditor(FragmentWindow.FragmentFile selected) {
        openWorld((backdrop, sprites, prototypes) -> new FragmentEditorScreen(session, audioService,
            this::showMainMenu, backdrop, sprites, prototypes, new GameState(), selected));
    }

    public void showSingleplayer(Scenario scenario) {
        openSingleplayer(prototypes -> {
            var state = new GameState();
            scenario.start(prototypes, state.entities, state.roster);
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
