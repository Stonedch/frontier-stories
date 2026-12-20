package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.button.UiButton;

import java.util.List;
import java.util.function.Consumer;

public final class TimeControls extends Table {
    private final List<Float> speeds;

    private final UiButton[] buttons;

    public TimeControls(UiTheme theme, List<Float> speeds, Consumer<Float> onSpeedSelected) {
        setBackground(theme.panel);
        pad(6);
        this.speeds = List.copyOf(speeds);
        buttons = new UiButton[speeds.size()];
        for (int i = 0; i < buttons.length; i++) {
            if (i > 0 && i % 5 == 0) row();
            float speed = speeds.get(i);
            var style = speed == 0 ? theme.warning : theme.accent;
            String label = Localization.speedLabel(speed);
            var button = new UiButton(label, style, () -> onSpeedSelected.accept(speed));
            button.setProgrammaticChangeEvents(false);
            buttons[i] = button;
            add(button).grow().uniformX().space(2);
        }
    }

    public void setSpeed(float speed) {
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setChecked(speeds.get(i) == speed);
        }
    }
}
