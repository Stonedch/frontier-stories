package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.common.components.NeedsComponent;
import frontierstories.common.config.NeedsSettings;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class NeedsPanel extends Table {
    public enum View { ALL, ALERTS, PENALTIES }

    private final SquadSelection selection;

    private final View view;

    private final UiTheme theme;

    private final List<Line> lines = new ArrayList<>();

    private final class Line {
        private final String id;

        private final String name;

        private final NeedsSettings.Need need;

        private final UiLabel label;

        private double displayed = -1;

        private NeedsSettings.Threshold active;

        Line(String id, NeedsSettings.Need need) {
            this.id = id;
            this.need = need;
            name = Localization.textOrDefault("needs." + id, id);
            label = new UiLabel("", theme.label, view == View.ALERTS ? Align.right : Align.left);
        }

        boolean update(NeedsComponent needs) {
            double value = needs == null ? 0 : needs.values().get(id);
            var threshold = need.activeThreshold(value);
            boolean visible = needs != null && (view == View.ALL || threshold != null);
            double next = visible ? Math.floor(value * 10) / 10 : -1;
            if (next == displayed && threshold == active) return false;
            boolean changed = visible != (displayed >= 0);
            displayed = next;
            active = threshold;
            if (visible) {
                label.setStyle(active == null ? theme.label : theme.penalty);
                label.setText(view == View.PENALTIES
                    ? Localization.format("needs.penalty", name, number(active.statPenaltyPercent()))
                    : Localization.format("needs.value", name, number(displayed), number(need.maximum())));
            }
            return changed;
        }
    }

    public NeedsPanel(UiTheme theme, SquadSelection selection, View view) {
        this.theme = theme;
        this.selection = selection;
        this.view = view;
        setTouchable(Touchable.disabled);
        NeedsSettings.NEEDS.forEach((id, need) -> lines.add(new Line(id, need)));
    }

    private static String number(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    @Override
    public void act(float delta) {
        var unit = selection.primary();
        var needs = unit == null ? null : unit.get(NeedsComponent.class);
        boolean rebuild = false;
        for (var line : lines) rebuild |= line.update(needs);
        if (rebuild) {
            clearChildren();
            if (view == View.ALL && needs != null) {
                add(new UiLabel(Localization.text("needs.title"), theme.title, Align.left)).growX().row();
            }
            for (var line : lines) {
                if (line.displayed >= 0) add(line.label).growX().padTop(3).row();
            }
        }
        super.act(delta);
    }
}
