package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.common.components.StatsComponent;
import frontierstories.common.config.StatDefinition;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.text;

public final class StatBlock extends Table {
    private final UiTheme theme;

    private final UiLabel levelLabel;

    private final UiLabel experienceLabel;

    private final StatDefinition stat;

    private final UiButton summary;

    private int lastLevel = -1;

    private float lastMultiplier;

    private BigInteger lastExperience;

    public StatBlock(UiTheme theme, String key, StatDefinition stat, SquadSelection selection, Consumer<StatBlock> select) {
        this.theme = theme;
        this.stat = stat;
        setBackground(theme.panel);
        setTouchable(Touchable.enabled);
        pad(16);
        defaults().growX().left();
        summary = new UiButton(text(key), theme.accent, () -> select.accept(this));
        summary.setProgrammaticChangeEvents(false);
        summary.getLabel().setAlignment(Align.left);
        summary.getLabelCell().padLeft(6).padRight(8);
        levelLabel = new UiLabel("", theme.label, Align.left);
        experienceLabel = new UiLabel("", theme.label, Align.left);
        summary.add(levelLabel).padRight(8);
        summary.add(experienceLabel).growX().padRight(6);
        add(new NeedsPanel(theme, selection, NeedsPanel.View.PENALTIES)).row();
        section(theme, "stats.affects", stat.affects());
        section(theme, "stats.training", stat.training());
    }

    public UiButton summary() {
        return summary;
    }

    private void section(UiTheme theme, String key, List<String> entries) {
        if (entries.isEmpty()) return;
        add(new UiLabel(text(key), theme.title, Align.left)).padTop(6).row();
        for (String entry : entries) {
            var line = new UiLabel("- " + text(entry), theme.label, Align.left);
            line.setWrap(true);
            add(line).padLeft(12).minHeight(24).row();
        }
    }

    public void update(int level, BigDecimal xp, float multiplier) {
        var experience = xp.toBigInteger();
        if (level == lastLevel && multiplier == lastMultiplier && experience.equals(lastExperience)) return;
        lastLevel = level;
        lastMultiplier = multiplier;
        lastExperience = experience;
        levelLabel.setStyle(multiplier < 1 ? theme.penalty : theme.label);
        levelLabel.setText(Localization.format("stats.level", StatsComponent.effectiveLevel(level, multiplier), stat.maxLevel()));
        experienceLabel.setText(level == stat.maxLevel() ? text("stats.max")
            : Localization.format("stats.experience", experience, stat.requiredXp(level).toBigIntegerExact()));
    }
}
