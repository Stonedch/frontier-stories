package frontierstories.client.screen;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.components.TileGrid;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.window.SaveFragmentWindow;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.audio.AudioService;
import frontierstories.client.config.SessionSettings;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.systems.LightingSystem;
import frontierstories.client.presentation.systems.background.render.SpaceBackdrop;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.ui.components.DeveloperOverlay;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.window.FragmentWindow;
import frontierstories.client.ui.window.TileWindow;
import frontierstories.client.ui.window.SpawnPrototypeWindow;
import frontierstories.client.ui.window.EntityEditorWindow;
import frontierstories.client.presentation.PresentationPipeline;
import frontierstories.client.presentation.systems.sprites.SpriteRenderSystem;
import java.util.function.BooleanSupplier;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.GameState;
import frontierstories.common.simulation.TileMap;

import static frontierstories.client.localization.Localization.text;

public final class FragmentEditorScreen extends GameScreen {
    private final Runnable back;

    private final SpriteRegistry sprites;

    private final TileMap map;

    private final PrototypeRegistry prototypes;

    private final FragmentWindow.FragmentFile selected;

    private SaveFragmentWindow save;

    public FragmentEditorScreen(SessionSettings session, AudioService audio, Runnable back, SpaceBackdrop backdrop,
                            SpriteRegistry sprites, PrototypeRegistry prototypes, GameState state,
                            FragmentWindow.FragmentFile selected) {
        super(session, audio, state, back, backdrop, sprites, null, prototypes);
        this.back = back;
        this.sprites = sprites;
        this.prototypes = prototypes;
        map = state.tiles;
        this.selected = selected;
        if (selected != null) selected.fragment().restore(state, prototypes);
    }

    @Override
    protected void setupWorld(PresentationContext context, PresentationPipeline presentation, LightingSystem lighting) {
        presentation.addSystem(new SpriteRenderSystem(context, sprites, lighting));
        var stage = context.stage();
        var theme = stage.theme();
        developer = createTools(context, true);
        var spawn = new SpawnPrototypeWindow(stage, developer);
        var editor = new EntityEditorWindow(stage, entityRegistry(), prototypes, sprites, roster);
        var tiles = new TileWindow(stage, developer);
        var coordinates = new UiLabel("", theme.label, Align.right);
        var title = new UiLabel("", theme.label, Align.left);
        title.setEllipsis(true);
        save = new SaveFragmentWindow(stage, map, entityRegistry(), selected, title, back);
        stage.addActor(new TileGrid(context, coordinates));
        stage.addActor(new DeveloperOverlay(context, sprites, () -> developer));
        var bar = new Table();
        bar.setFillParent(true);
        bar.setTouchable(Touchable.childrenOnly);
        bar.bottom().pad(12);
        bar.defaults().height(34).space(6);
        var info = new Table();
        info.setBackground(theme.panel);
        info.pad(0, 12, 0, 12);
        info.add(title).minWidth(0).growX();
        info.add(coordinates).padLeft(8);
        var tools = new Table();
        tools.defaults().height(34).space(6).minWidth(0).growX().pad(0);
        tools.add(tool("developer.spawn", theme.accent, spawn::open, () -> developer.prototype() != null)).prefWidth(186);
        tools.add(tool("developer.edit", theme.accent, () -> developer.toggleEdit(editor::edit), developer::editing)).prefWidth(140);
        tools.add(tool("developer.duplicate", theme.accent, developer::toggleDuplicate, developer::duplicating)).prefWidth(126);
        tools.add(tool("developer.delete", theme.warning, developer::toggleDelete, developer::deleting)).prefWidth(160);
        tools.add(tool("developer.tiles", theme.accent, tiles::open, developer::tiling)).prefWidth(100);
        bar.add(tools).minWidth(0).fillX();
        bar.add(info).minWidth(140).prefWidth(240).growX();
        bar.add(new UiButton(text("menu.title"), theme.primary, this::openMenu)).width(100);
        stage.addActor(bar);
        tiles.open();
        tiles.setPosition(12, Math.max(54, stage.getHeight() - tiles.getHeight() - 12));
        developer.toggleTile(developer.tiles().getFirst().id());
    }

    private UiButton tool(String key, com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle style,
                          Runnable action, BooleanSupplier active) {
        var button = new UiButton(text(key), style, action);
        button.getLabel().setEllipsis(true);
        button.setProgrammaticChangeEvents(false);
        button.addAction(com.badlogic.gdx.scenes.scene2d.actions.Actions.forever(
            com.badlogic.gdx.scenes.scene2d.actions.Actions.run(() -> button.setChecked(active.getAsBoolean()))));
        return button;
    }

    @Override
    protected void openMenu() { save.open(); }
}
