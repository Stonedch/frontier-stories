package com.stonedch.frontierstories.ui.window;

import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.ecs.component.Spacewalking;
import com.stonedch.frontierstories.ecs.component.UnitStats;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.text.NumberFormat;
import java.util.Locale;

public final class UnitStatsWindow extends FloatingWindow {
    private static final float MIN_WIDTH = 440f;
    private static final float PREFERRED_WIDTH = 500f;
    private static final float EXTRA_WIDTH = 24f;

    private final UiLabel skillLabel;
    private final UiLabel speedValue;
    private final UiLabel progressValue;
    private Spacewalking skill;
    private int level = -1;
    private long experience = -1;
    private float speed;

    public UnitStatsWindow() {
        super(Localization.getInstance().get("unit.stats"));
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        skillLabel = new UiLabel("", font, palette.mutedText);
        speedValue = new UiLabel("", font, palette.text);
        progressValue = new UiLabel("", font, palette.text);
        var content = getContentTable();
        content.defaults().left().spaceBottom(8f);
        content.add(skillLabel).padRight(16f);
        content.add(speedValue).expandX().right().row();
        content.add(progressValue).colspan(2).growX();
    }

    @Override
    public float getMinWidth() {
        return Math.max(MIN_WIDTH, super.getPrefWidth() + EXTRA_WIDTH);
    }

    @Override
    public float getPrefWidth() {
        return Math.max(PREFERRED_WIDTH, getMinWidth());
    }

    public void setMember(Entity member) {
        var currentSkill = member.get(Spacewalking.class);
        var stats = member.get(UnitStats.class);
        float currentSpeed = (stats == null ? UnitStats.DEFAULT : stats).spaceSpeed(currentSkill);
        int currentLevel = currentSkill == null ? -1 : currentSkill.level();
        long currentExperience = currentSkill == null ? -1 : currentSkill.experience();
        if (skill != currentSkill || level != currentLevel || experience != currentExperience || speed != currentSpeed) {
            skill = currentSkill;
            level = currentLevel;
            experience = currentExperience;
            speed = currentSpeed;
            updateLanguage();
        }
    }

    @Override
    protected void updateLanguage() {
        var localization = Localization.getInstance();
        getTitleLabel().setText(localization.get("unit.stats"));
        skillLabel.setText(localization.get("perks.name.eva"));
        var number = NumberFormat.getNumberInstance(Locale.forLanguageTag(localization.language()));
        number.setMaximumFractionDigits(2);
        speedValue.setText(skill == null ? "-" : localization.get("unit.speed_value").formatted(number.format(speed)));
        if (skill == null) {
            progressValue.setText("-");
        } else if (skill.isMaxLevel()) {
            progressValue.setText(localization.get("unit.perk_max_level").formatted(level));
        } else {
            progressValue.setText(localization.get("unit.perk_progress")
                .formatted(level, experience, skill.experienceRequired()));
        }
        if (getStage() != null && getWidth() < getMinWidth()) {
            fitToStage();
        }
    }
}
