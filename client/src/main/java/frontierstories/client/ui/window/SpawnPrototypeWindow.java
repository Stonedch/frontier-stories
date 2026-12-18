package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.DeveloperInput;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.Identifier;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static frontierstories.client.localization.Localization.text;

public final class SpawnPrototypeWindow extends ModalWindow {
    private final DeveloperInput tools;

    private final Map<Identifier, UiButton> buttons = new LinkedHashMap<>();

    private final UiLabel hint;

    private final Table results = new Table();

    private final TextField search;

    public SpawnPrototypeWindow(UiStage stage, DeveloperInput tools) {
        super(stage, 360, text("developer.spawn"));
        this.tools = tools;
        var theme = stage.theme();
        content.top().defaults().growX().space(6);
        hint = new UiLabel(text("developer.choosePrototype"), theme.title, Align.left);
        content.add(hint).height(24).row();
        search = new TextField("", theme.textField);
        search.setMessageText(text("developer.search"));
        content.add(search).height(34).row();
        content.add(new Divider(theme)).height(1).row();
        content.add(results).row();
        for (var id : tools.prototypes()) {
            var button = new UiButton(id.toString(), theme.accent, () -> tools.toggleSpawn(id));
            button.getLabel().setEllipsis(true);
            button.setProgrammaticChangeEvents(false);
            buttons.put(id, button);
        }
        search.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                filter();
            }
        });
        filter();
    }

    private void filter() {
        var query = search.getText().strip().toLowerCase(Locale.ROOT);
        results.clearChildren();
        buttons.forEach((id, button) -> {
            if (id.toString().toLowerCase(Locale.ROOT).contains(query)) {
                results.add(button).growX().height(34).space(6).row();
            }
        });
        if (results.getChildren().size == 0) {
            results.add(new UiLabel(text("developer.noResults"), stage.theme().title, Align.center)).growX();
        }
        results.invalidateHierarchy();
    }

    @Override
    public void open() {
        if (tools.deleting() || tools.editing() || tools.duplicating() || tools.tiling()) tools.cancel();
        super.open();
    }

    @Override
    public void act(float delta) {
        buttons.forEach((id, button) -> button.setChecked(id.equals(tools.prototype())));
        hint.setText(text(tools.prototype() == null ? "developer.choosePrototype"
            : tools.placingOnGrid() ? "developer.painting" : "developer.placing"));
        super.act(delta);
    }

    @Override
    public void requestClose() {
        if (tools.prototype() != null) tools.cancel();
        super.requestClose();
    }
}
