package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import java.util.Locale;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiSelector;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.UiStepper;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.components.ComponentForm;
import frontierstories.common.components.ComponentType;
import frontierstories.common.ecs.Entity;
import frontierstories.common.ecs.EntityRegistry;

import java.util.ArrayList;
import java.util.List;

import static frontierstories.client.localization.Localization.text;

final class ComponentWindow extends ModalWindow {
    private final EntityRegistry entities;

    private final Entity entity;

    private final ComponentType<?> type;

    private final ComponentForm.Context context;

    private final boolean installed;

    private final List<Runnable> inputs = new ArrayList<>();

    private final UiLabel status;

    private Runnable apply;

    ComponentWindow(UiStage stage, EntityRegistry entities, Entity entity, ComponentType<?> type,
                    ComponentForm.Context context) {
        super(stage, 490, Localization.editorLabel(type.type().getSimpleName()));
        this.entities = entities;
        this.entity = entity;
        this.type = type;
        this.context = context;
        installed = type.present(entity);
        status = new UiLabel("", stage.theme().title, Align.left);
        content.top();
        reload();
    }

    private boolean valid() {
        return entities.contains(entity) && type.present(entity) == installed;
    }

    @Override
    public void act(float delta) {
        if (!valid()) {
            requestClose();
            return;
        }
        super.act(delta);
    }

    private void reload() {
        if (!valid()) {
            requestClose();
            return;
        }
        var theme = stage.theme();
        var form = new ComponentForm(context);
        apply = type.bind(entity, form);
        content.clearChildren();
        inputs.clear();
        status.setText("");
        var fields = form.fields();
        for (var field : fields) {
            if (field.kind() == ComponentForm.Kind.ITEM_RATE) continue;
            content.add(new UiLabel(Localization.editorLabel(field.name()), theme.title, Align.left))
                .width(124).left().padRight(8);
            content.add(widget(field)).minWidth(0).growX().height(32).padBottom(4).row();
        }
        var rates = fields.stream().filter(field -> field.kind() == ComponentForm.Kind.ITEM_RATE)
            .sorted(java.util.Comparator.comparing(field -> field.initial() == null)).toList();
        if (!rates.isEmpty()) addItems(rates);
        content.add(status).colspan(2).growX().height(24).row();
        var actions = new Table();
        actions.add(new UiButton(text("editor.reload"), theme.primary, this::reload)).growX().height(34).padRight(6);
        actions.add(new UiButton(text(installed ? "editor.apply" : "editor.add"), theme.accent, this::commit))
            .growX().height(34);
        content.add(actions).colspan(2).growX();
    }

    private void addItems(List<ComponentForm.Field<?>> fields) {
        var theme = stage.theme();
        var search = new TextField("", theme.textField);
        search.setMessageText(text("developer.search"));
        var results = new Table();
        var rows = fields.stream().map(this::itemRate).toList();
        var count = new UiLabel("", theme.label, Align.center);
        class Pages extends ChangeListener {
            private int page;

            void show(int requested) {
                var query = search.getText().strip().toLowerCase(Locale.ROOT);
                var matches = new ArrayList<Table>();
                for (int i = 0; i < fields.size(); i++) {
                    if (fields.get(i).name().toLowerCase(Locale.ROOT).contains(query)) matches.add(rows.get(i));
                }
                int pages = Math.max(1, Math.ceilDiv(matches.size(), 7));
                page = Math.clamp(requested, 0, pages - 1);
                results.clearChildren();
                for (int i = page * 7; i < Math.min(matches.size(), (page + 1) * 7); i++) {
                    results.add(matches.get(i)).growX().height(34).space(4).row();
                }
                count.setText(matches.isEmpty() ? text("developer.noResults") : (page + 1) + " / " + pages);
                results.invalidateHierarchy();
            }

            @Override
            public void changed(ChangeEvent event, Actor actor) { show(0); }
        }

        var pages = new Pages();
        search.addListener(pages);
        var nav = new Table();
        nav.add(new UiButton("<", theme.primary, () -> pages.show(pages.page - 1))).size(40, 32);
        nav.add(count).growX();
        nav.add(new UiButton(">", theme.primary, () -> pages.show(pages.page + 1))).size(40, 32);
        content.add(new UiLabel(text("editor.items"), theme.title, Align.left)).colspan(2).growX().row();
        content.add(search).colspan(2).growX().height(32).padBottom(6).row();
        content.add(results).colspan(2).growX().row();
        content.add(nav).colspan(2).growX().padTop(6).row();
        pages.show(0);
    }

    private Table itemRate(ComponentForm.Field<?> field) {
        var theme = stage.theme();
        var selected = new UiButton(field.name(), theme.accent, () -> status.setText(""));
        selected.setChecked(field.initial() != null);
        selected.getLabel().setEllipsis(true);
        var rate = new TextField(field.initial() == null ? "1" : field.initial(), theme.textField);
        rate.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) { selected.setChecked(true); }
        });
        inputs.add(() -> field.set(selected.isChecked() ? rate.getText() : null));
        var row = new Table();
        row.add(selected).minWidth(0).grow().padRight(8);
        row.add(stepper(rate)).width(150);
        return row;
    }

    private Actor widget(ComponentForm.Field<?> field) {
        var theme = stage.theme();
        if (field.kind() == ComponentForm.Kind.SELECT) {
            var selector = new UiSelector<>(theme, field.options(), field.initial(), Localization::editorLabel);
            inputs.add(() -> field.set(selector.value()));
            return selector;
        }
        var input = new TextField(field.initial(), theme.textField);
        inputs.add(() -> field.set(input.getText()));
        if (field.kind() == ComponentForm.Kind.COLOR) input.setMessageText("#RRGGBB");
        if (field.kind() == ComponentForm.Kind.NUMBER) {
            input.setMessageText("0");
            return stepper(input);
        }
        return input;
    }

    private UiStepper stepper(TextField input) {
        return new UiStepper(stage.theme(), input, delta -> {
            try {
                float value = input.getText().isEmpty() ? 0 : ComponentForm.parseNumber(input.getText());
                input.setText(Float.toString(value + delta));
            } catch (IllegalArgumentException ex) {
                status.setText(text(ex.getMessage()));
            }
        });
    }

    private void commit() {
        if (!valid()) {
            requestClose();
            return;
        }
        try {
            inputs.forEach(Runnable::run);
            apply.run();
            requestClose();
        } catch (IllegalArgumentException error) {
            status.setText(text(error.getMessage()));
        }
    }
}
