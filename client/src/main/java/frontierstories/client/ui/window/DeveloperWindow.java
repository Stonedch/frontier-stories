package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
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

    private final PlacementWindow picker;

    private final UiButton paint;

    private final UiButton delete;

    private final UiButton edit;

    private final UiButton duplicate;

    public DeveloperWindow(UiStage stage, DeveloperInput tools, Consumer<Entity> openEditor, Runnable openSettings) {
        super(stage, 330, text("developer.title"));
        this.tools = tools;
        var theme = stage.theme();
        content.top().defaults().growX();
        picker = new PlacementWindow(stage, tools);

        var placement = group("developer.placement");
        spawn = new UiButton(text("developer.spawn"), theme.accent, picker::openPrototypes);
        fragment = new UiButton(text("developer.fragment"), theme.accent, this::openFragments);
        paint = new UiButton(text("developer.tiles"), theme.accent, picker::openTiles);
        placement.add(spawn).colspan(2).row();
        placement.add(fragment).uniformX();
        placement.add(paint).uniformX();

        var entities = group("developer.entities");
        edit = new UiButton(text("developer.editAction"), theme.accent, () -> tools.toggleEdit(openEditor));
        duplicate = new UiButton(text("developer.duplicate"), theme.accent, tools::toggleDuplicate);
        delete = new UiButton(text("developer.delete"), theme.warning, tools::toggleDelete);
        entities.add(edit).uniformX();
        entities.add(duplicate).uniformX().row();
        entities.add(delete).colspan(2);
        content.add(new Divider(theme)).height(1).padBottom(6).row();
        content.add(new UiButton(text("developer.settings"), theme.primary, openSettings)).height(34).row();
        for (var button : new UiButton[]{spawn, fragment, paint, edit, duplicate, delete}) {
            button.setProgrammaticChangeEvents(false);
        }
    }

    private Table group(String key) {
        var heading = new Table();
        heading.add(new UiLabel(text(key), stage.theme().title, Align.left)).padRight(10);
        heading.add(new Divider(stage.theme())).growX().height(1);
        content.add(heading).padBottom(6).row();
        var buttons = new Table();
        buttons.defaults().growX().height(34).space(6);
        content.add(buttons).spaceBottom(14).row();
        return buttons;
    }

    private void openFragments() {
        tools.cancel();
        FragmentWindow.picker(stage, tools::selectFragment).open();
    }

    public static void closeAll(UiStage stage) {
        var actors = stage.getActors();
        for (int i = actors.size - 1; i >= 0; i--) {
            var actor = actors.get(i);
            if (actor instanceof DeveloperWindow || actor instanceof PlacementWindow
                    || actor instanceof FragmentWindow || actor instanceof EntityEditorWindow || actor instanceof ComponentWindow) {
                ((ModalWindow) actor).requestClose();
            }
        }
    }

    public void restoreWindows() {
        if (stage.wasOpen(DeveloperWindow.class)) open();
        if (stage.wasOpen(PlacementWindow.class)) {
            if (tools.tiling()) picker.openTiles();
            else picker.openPrototypes();
        }
        if (stage.wasOpen(FragmentWindow.class)) openFragments();
    }

    @Override
    public void act(float delta) {
        spawn.setChecked(tools.prototype() != null);
        fragment.setChecked(tools.fragment() != null);
        paint.setChecked(tools.tiling());
        delete.setChecked(tools.deleting());
        edit.setChecked(tools.editing());
        duplicate.setChecked(tools.duplicating());
        super.act(delta);
    }

    @Override
    public void requestClose() {
        if (tools.deleting() || tools.editing() || tools.duplicating() || tools.fragment() != null) tools.cancel();
        super.requestClose();
    }
}
