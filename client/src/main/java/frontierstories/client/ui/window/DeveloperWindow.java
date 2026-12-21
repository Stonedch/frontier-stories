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

    private final UiButton template;

    private final UiButton create;

    private final UiButton apply;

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
        template = new UiButton(text("developer.template"), theme.accent, this::openTemplates);
        paint = new UiButton(text("developer.tiles"), theme.accent, picker::openTiles);
        placement.add(spawn).growX();
        placement.add(paint).row();

        var templates = group("developer.templates");
        create = new UiButton(text("template.create"), theme.accent, tools::toggleSelection);
        apply = new UiButton(text("editor.apply"), theme.primary, this::applySelection);
        apply.setDisabled(true);
        templates.add(template).colspan(2).row();
        templates.add(create).uniformX();
        templates.add(apply).uniformX();

        var entities = group("developer.entities");
        edit = new UiButton(text("developer.editAction"), theme.accent, () -> tools.toggleEdit(openEditor));
        duplicate = new UiButton(text("developer.duplicate"), theme.accent, tools::toggleDuplicate);
        delete = new UiButton(text("developer.delete"), theme.warning, tools::toggleDelete);
        entities.add(edit).uniformX();
        entities.add(duplicate).uniformX().row();
        entities.add(delete).colspan(2);
        content.add(new Divider(theme)).height(1).padBottom(6).row();
        content.add(new UiButton(text("developer.settings"), theme.primary, openSettings)).height(34).row();
        for (var button : new UiButton[]{spawn, template, create, paint, edit, duplicate, delete}) {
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

    private void applySelection() {
        if (tools.area() == null) return;
        var draft = tools.captureSelection();
        tools.cancel();
        new CreateTemplateWindow(stage, draft).open();
    }

    private void openTemplates() {
        tools.cancel();
        new TemplateWindow(stage, tools::selectTemplate).open();
    }

    public static void closeAll(UiStage stage) {
        var actors = stage.getActors();
        for (int i = actors.size - 1; i >= 0; i--) {
            var actor = actors.get(i);
            if (actor instanceof DeveloperWindow || actor instanceof PlacementWindow
                    || actor instanceof TemplateWindow || actor instanceof CreateTemplateWindow
                    || actor instanceof EntityEditorWindow || actor instanceof ComponentWindow) {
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
        if (stage.wasOpen(TemplateWindow.class)) openTemplates();
    }

    @Override
    public void act(float delta) {
        spawn.setChecked(tools.prototype() != null);
        template.setChecked(tools.template() != null);
        create.setChecked(tools.selecting());
        apply.setDisabled(tools.area() == null);
        paint.setChecked(tools.tiling());
        delete.setChecked(tools.deleting());
        edit.setChecked(tools.editing());
        duplicate.setChecked(tools.duplicating());
        super.act(delta);
    }

    @Override
    public void requestClose() {
        if (tools.selecting() || tools.deleting() || tools.editing() || tools.duplicating() || tools.template() != null) tools.cancel();
        super.requestClose();
    }
}
