package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ConfirmationWindow;
import frontierstories.common.components.ComponentForm;
import frontierstories.common.components.ComponentType;
import frontierstories.common.components.NameComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.SquadRoster;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static frontierstories.client.localization.Localization.editorLabel;
import static frontierstories.client.localization.Localization.format;
import static frontierstories.client.localization.Localization.text;

public final class EntityEditorWindow extends SearchWindow {
    private final ButtonGroup<UiButton> tabs = new ButtonGroup<>();

    private final UiLabel targetName;

    private final EntityRegistry entities;

    private final ComponentForm.Context context;

    private final UiLabel status;

    private Entity entity;

    private final Set<ComponentType<?>> installed = new HashSet<>();

    public EntityEditorWindow(UiStage stage, EntityRegistry entities, PrototypeRegistry prototypes,
                              SpriteRegistry sprites, SquadRoster roster) {
        super(stage, "developer.edit", "editor.search");
        this.entities = entities;
        context = new ComponentForm.Context(prototypes, sprites.ids(), roster);
        status = new UiLabel("", stage.theme().title, Align.left);
        targetName = new UiLabel("", stage.theme().label, Align.left);
        targetName.setEllipsis(true);
        toolbar.add(targetName).minWidth(0).height(24).row();
        var navigation = new Table();
        navigation.defaults().uniformX().growX().height(34).space(6);
        for (var key : new String[]{"editor.installed", "editor.available"}) {
            var tab = new UiButton(text(key), stage.theme().accent, this::refresh);
            tabs.add(tab);
            navigation.add(tab);
        }
        toolbar.add(navigation).row();
        toolbar.add(search).height(34).row();
        toolbar.add(status).row();
    }

    public void edit(Entity target) {
        entity = target;
        tabs.getButtons().first().setChecked(true);
        search.setText("");
        status.setText("");
        updateComponents();
        open();
    }

    @Override
    public void act(float delta) {
        if (!entities.contains(entity)) {
            requestClose();
            return;
        }
        var name = entity.get(NameComponent.class);
        var id = entity.prototypeId();
        targetName.setText((name == null ? "" : name.nickname() + "  ") + (id == null ? "" : id.toString()));
        for (var type : ComponentType.TYPES) {
            if (installed.contains(type) != type.present(entity)) {
                updateComponents();
                break;
            }
        }
        super.act(delta);
    }

    private void updateComponents() {
        installed.clear();
        for (var type : ComponentType.TYPES) if (type.present(entity)) installed.add(type);
        refresh();
    }

    @Override
    protected void populate(String query) {
        boolean present = tabs.getCheckedIndex() == 0;
        var theme = stage.theme();
        for (var type : ComponentType.TYPES) {
            if (installed.contains(type) != present) continue;
            var key = type.type().getSimpleName();
            var caption = editorLabel(key);
            if (!caption.toLowerCase(Locale.ROOT).contains(query) && !key.toLowerCase(Locale.ROOT).contains(query)) continue;
            var target = entity;
            var row = new Table();
            var label = new UiLabel(caption, theme.label, Align.left);
            label.setEllipsis(true);
            row.add(label).minWidth(0).growX().padRight(8);
            var action = text(present ? "developer.editAction" : "editor.add");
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
