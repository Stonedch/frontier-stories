package com.stonedch.frontierstories.ui.window;

import com.stonedch.frontierstories.features.unit.Unit;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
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
    private Unit.TravelStats skill;
    private int level = -1;
    private long experience = -1;
    private float speed;

    public UnitStatsWindow(UiStyle ui, Localization translations) {
        super(ui, translations, translations.get("unit.stats"));
        var palette = ui.palette();
        var font = ui.fonts().primary();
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

    public void setMember(Unit member) {
        var currentSkill = member.travelStats();
        float currentSpeed = currentSkill.speed();
        int currentLevel = currentSkill.level();
        long currentExperience = currentSkill.experience();
        if (!currentSkill.equals(skill) || level != currentLevel || experience != currentExperience || speed != currentSpeed) {
            skill = currentSkill;
            level = currentLevel;
            experience = currentExperience;
            speed = currentSpeed;
            updateLanguage();
        }
    }

    @Override
    protected void updateLanguage() {
        var localization = translations;
        getTitleLabel().setText(localization.get("unit.stats"));
        skillLabel.setText(localization.get("perks.name.eva"));
        var number = NumberFormat.getNumberInstance(Locale.forLanguageTag(localization.language()));
        number.setMaximumFractionDigits(2);
        speedValue.setText(skill == null ? "-" : localization.get("unit.speed_value").formatted(number.format(speed)));
        if (skill == null) {
            progressValue.setText("-");
        } else if (skill.maxLevel()) {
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
