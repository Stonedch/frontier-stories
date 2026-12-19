package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ConfirmationWindow;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.components.ComponentForm;
import frontierstories.common.components.ComponentType;
import frontierstories.common.ecs.Entity;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.SquadRoster;

import java.util.HashSet;
import java.util.Set;

import static frontierstories.client.localization.Localization.editorLabel;
import static frontierstories.client.localization.Localization.format;
import static frontierstories.client.localization.Localization.text;

public final class EntityEditorWindow extends ModalWindow {
    private final EntityRegistry entities;

    private final ComponentForm.Context context;

    private final UiLabel status;

    private Entity entity;

    private final Set<ComponentType<?>> installed = new HashSet<>();

    public EntityEditorWindow(UiStage stage, EntityRegistry entities, PrototypeRegistry prototypes,
                              SpriteRegistry sprites, SquadRoster roster) {
        super(stage, 430, text("developer.edit"));
        this.entities = entities;
        context = new ComponentForm.Context(prototypes, sprites.ids(), roster);
        status = new UiLabel("", stage.theme().title, Align.left);
        content.top();
    }

    public void edit(Entity target) {
        entity = target;
        status.setText("");
        refresh();
        open();
    }

    @Override
    public void act(float delta) {
        if (!entities.contains(entity)) {
            requestClose();
            return;
        }
        for (var type : ComponentType.TYPES) {
            if (installed.contains(type) != type.present(entity)) {
                refresh();
                break;
            }
        }
        super.act(delta);
    }

    private void refresh() {
        installed.clear();
        for (var type : ComponentType.TYPES) if (type.present(entity)) installed.add(type);
        content.clearChildren();
        content.defaults().growX().space(5);
        group(true);
        group(false);
        content.add(status).height(22);
        invalidateHierarchy();
    }

    private void group(boolean present) {
        var theme = stage.theme();
        var types = ComponentType.TYPES.stream().filter(type -> installed.contains(type) == present).toList();
        if (types.isEmpty()) return;
        var title = text(present ? "editor.installed" : "editor.available");
        content.add(new UiLabel(title, theme.title, Align.left)).padTop(5).row();
        content.add(new Divider(theme)).height(1).row();
        for (var type : types) {
            var target = entity;
            var row = new Table();
            var label = new UiLabel(editorLabel(type.type().getSimpleName()), theme.label, Align.left);
            label.setEllipsis(true);
            row.add(label).minWidth(0).growX().padRight(8);
            var action = text(present ? "editor.edit" : "editor.add");
            row.add(new UiButton(action, theme.primary, () -> {
                if (entities.contains(target) && type.present(target) == present) {
                    new ComponentWindow(stage, entities, target, type, context).open();
                }
            })).size(84, 32);
            if (present) {
                row.add(new UiButton(text("editor.remove"), theme.danger, () -> confirm(target, type)))
                    .size(88, 32).padLeft(6);
            }
            content.add(row).row();
        }
    }

    private void confirm(Entity target, ComponentType<?> type) {
        var question = format(type.confirmation(), editorLabel(type.type().getSimpleName()));
        new ConfirmationWindow(stage, question, text("editor.remove"), () -> {
            if (!stage.session().general().developerMode() || !entities.contains(target) || !type.present(target)) return;
            try {
                type.remove().accept(target, context);
                status.setText("");
            } catch (IllegalArgumentException error) {
                status.setText(text(error.getMessage()));
            }
        }).open();
    }
}
