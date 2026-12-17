package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.common.config.StatDefinition;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;

import static frontierstories.client.localization.Localization.text;

public final class StatBlock extends Table {
    private final String title;

    private final StatDefinition stat;

    private final UiLabel summary;

    private int lastLevel = -1;

    private BigInteger lastExperience;

    public StatBlock(UiTheme theme, String key, StatDefinition stat) {
        title = text(key);
        this.stat = stat;
        defaults().growX().left();
        summary = new UiLabel("", theme.label, Align.left);
        summary.setWrap(true);
        add(summary).minHeight(26).row();
        section(theme, "stats.affects", stat.affects());
        section(theme, "stats.training", stat.training());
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

    public void update(int level, BigDecimal xp) {
        var experience = xp.toBigInteger();
        if (level == lastLevel && experience.equals(lastExperience)) return;
        lastLevel = level;
        lastExperience = experience;
        summary.setText(level == stat.maxLevel() ? Localization.format("stats.max", title, level)
            : Localization.format("stats.summary", title, level, stat.maxLevel(), experience, stat.requiredXp(level).toBigIntegerExact()));
    }
}
