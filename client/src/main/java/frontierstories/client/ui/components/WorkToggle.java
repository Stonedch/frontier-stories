package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.button.UiButton;

import static frontierstories.client.localization.Localization.text;

public final class WorkToggle extends Table {
    private final SquadSelection selection;

    private final UiButton button;

    public WorkToggle(UiTheme theme, SquadSelection selection) {
        this.selection = selection;
        setBackground(theme.panel);
        pad(6);
        button = new UiButton(text("unit.work"), theme.accent, selection::toggleWork);
        button.setProgrammaticChangeEvents(false);
        add(button).width(78).growY();
        refresh();
    }

    private void refresh() {
        button.setDisabled(selection.members().isEmpty());
        button.setChecked(selection.allWorking());
    }

    @Override
    public void act(float delta) {
        refresh();
        super.act(delta);
    }
}
