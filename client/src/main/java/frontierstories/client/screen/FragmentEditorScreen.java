package frontierstories.client.screen;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.components.TileGrid;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.window.SaveFragmentWindow;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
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
        var info = new Table();
        info.setBackground(theme.panel);
        info.pad(0, 12, 0, 12);
        info.add(title).minWidth(0).growX();
        info.add(coordinates).padLeft(8);
        var tools = new Table();
        tools.defaults().height(34).space(6).minWidth(0).growX();
        tools.add(tool("developer.spawn", theme.accent, spawn::open, () -> developer.prototype() != null));
        tools.add(tool("developer.edit", theme.accent, () -> developer.toggleEdit(editor::edit), developer::editing));
        tools.add(tool("developer.duplicate", theme.accent, developer::toggleDuplicate, developer::duplicating));
        tools.add(tool("developer.delete", theme.warning, developer::toggleDelete, developer::deleting));
        tools.add(tool("developer.tiles", theme.accent, tiles::open, developer::tiling));
        var menu = new UiButton(text("menu.title"), theme.primary, this::openMenu);
        var bar = new WidgetGroup() {
            @Override
            public void layout() {
                float width = getWidth() - 24;
                float available = width - 100 - 6;
                float toolWidth = tools.getPrefWidth();
                float infoWidth = available - toolWidth - 6;
                if (infoWidth < Math.max(240, info.getMinWidth())) {
                    tools.setBounds(12, 12, available, 34);
                    float panelWidth = Math.min(width, Math.max(320, info.getMinWidth()));
                    info.setBounds(12 + width - panelWidth, 52, panelWidth, 34);
                } else {
                    tools.setBounds(12, 12, toolWidth, 34);
                    info.setBounds(12 + toolWidth + 6, 12, infoWidth, 34);
                }
                menu.setBounds(12 + width - 100, 12, 100, 34);
            }
        };
        bar.setFillParent(true);
        bar.setTouchable(Touchable.childrenOnly);
        bar.addActor(tools);
        bar.addActor(info);
        bar.addActor(menu);
        stage.addActor(bar);
        tiles.open();
        tiles.setPosition(12, Math.max(54, stage.getHeight() - tiles.getHeight() - 12));
        developer.toggleTile(developer.tiles().getFirst().id());
    }

    private UiButton tool(String key, com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle style,
                          Runnable action, BooleanSupplier active) {
        var button = new UiButton(text(key), style, action);
        button.getLabel().setEllipsis(true);
        button.getLabelCell().minWidth(0).growX().pad(0, 10, 0, 10);
        button.setProgrammaticChangeEvents(false);
        button.addAction(com.badlogic.gdx.scenes.scene2d.actions.Actions.forever(
            com.badlogic.gdx.scenes.scene2d.actions.Actions.run(() -> button.setChecked(active.getAsBoolean()))));
        return button;
    }

    @Override
    protected void openMenu() { save.open(); }
}
