package frontierstories.client.ui.window;

import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.DeveloperInput;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.text;

public final class DeveloperWindow extends ModalWindow {
    private final DeveloperInput tools;

    private final UiButton spawn;

    private final UiButton fragment;

    private final SpawnPrototypeWindow prototypes;

    private final TileWindow tiles;

    private final UiButton paint;

    private final UiButton delete;

    private final UiButton edit;

    private final UiButton duplicate;

    private final UiLabel hint;

    public DeveloperWindow(UiStage stage, DeveloperInput tools, Consumer<Entity> openEditor) {
        super(stage, 330, text("developer.title"));
        this.tools = tools;
        var theme = stage.theme();
        content.top().defaults().growX().space(6);
        hint = new UiLabel(text("developer.idle"), theme.title, Align.left);
        content.add(hint).height(24).row();
        content.add(new Divider(theme)).height(1).row();
        prototypes = new SpawnPrototypeWindow(stage, tools);
        spawn = new UiButton(text("developer.spawn"), theme.accent, prototypes::open);
        spawn.setProgrammaticChangeEvents(false);
        content.add(spawn).height(34).row();
        fragment = new UiButton(text("developer.spawnFragment"), theme.accent, this::openFragments);
        fragment.setProgrammaticChangeEvents(false);
        content.add(fragment).height(34).row();
        edit = new UiButton(text("developer.edit"), theme.accent, () -> tools.toggleEdit(openEditor));
        edit.setProgrammaticChangeEvents(false);
        content.add(edit).height(34).row();
        duplicate = new UiButton(text("developer.duplicate"), theme.accent, tools::toggleDuplicate);
        duplicate.setProgrammaticChangeEvents(false);
        content.add(duplicate).height(34).row();
        delete = new UiButton(text("developer.delete"), theme.warning, tools::toggleDelete);
        delete.setProgrammaticChangeEvents(false);
        content.add(delete).height(34).row();
        content.add(new Divider(theme)).height(1).row();
        tiles = new TileWindow(stage, tools);
        paint = new UiButton(text("developer.tiles"), theme.accent, tiles::open);
        paint.setProgrammaticChangeEvents(false);
        content.add(paint).height(34);
    }

    private void openFragments() {
        tools.cancel();
        FragmentWindow.picker(stage, tools::selectFragment).open();
    }

    public static void closeAll(UiStage stage) {
        var actors = stage.getActors();
        for (int i = actors.size - 1; i >= 0; i--) {
            var actor = actors.get(i);
            if (actor instanceof DeveloperWindow || actor instanceof SpawnPrototypeWindow || actor instanceof TileWindow
                    || actor instanceof FragmentWindow || actor instanceof EntityEditorWindow || actor instanceof ComponentWindow) {
                ((ModalWindow) actor).requestClose();
            }
        }
    }

    public void restoreWindows() {
        if (stage.wasOpen(DeveloperWindow.class)) open();
        if (stage.wasOpen(SpawnPrototypeWindow.class)) prototypes.open();
        if (stage.wasOpen(FragmentWindow.class)) openFragments();
        if (stage.wasOpen(TileWindow.class)) tiles.open();
    }

    @Override
    public void act(float delta) {
        spawn.setChecked(tools.prototype() != null);
        fragment.setChecked(tools.fragment() != null);
        paint.setChecked(tools.tiling());
        delete.setChecked(tools.deleting());
        edit.setChecked(tools.editing());
        duplicate.setChecked(tools.duplicating());
        hint.setText(text(tools.tiling() || tools.placingOnGrid() ? "developer.painting"
            : tools.deleting() ? "developer.deleting"
            : tools.editing() ? "developer.editing"
            : tools.choosingSource() ? "developer.chooseSource"
            : tools.duplicating() ? "developer.placing"
            : tools.prototype() != null || tools.fragment() != null ? "developer.placing" : "developer.idle"));
        super.act(delta);
    }

    @Override
    public void requestClose() {
        if (tools.deleting() || tools.editing() || tools.duplicating() || tools.fragment() != null) tools.cancel();
        super.requestClose();
    }
}
