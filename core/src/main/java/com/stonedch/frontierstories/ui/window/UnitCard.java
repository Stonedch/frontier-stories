package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.stonedch.frontierstories.features.unit.Unit;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.text.UiTextField;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

public final class UnitCard extends FloatingWindow {
    private final Map<String, UiLabel> captions = new LinkedHashMap<>();
    private final UiLabel race;
    private final UiLabel sex;
    private final UiLabel firstName;
    private final UiLabel lastName;
    private final UiTextField nickname;
    private final UiLabel height;
    private final UiLabel width;
    private Unit member;

    public UnitCard(UiStyle ui, Localization translations, BiConsumer<Unit, String> rename) {
        super(ui, translations, translations.get("unit.card"));
        var details = new Table();
        details.defaults().left().spaceBottom(6f);
        race = addField(details, "squad.species");
        sex = addField(details, "squad.sex");
        firstName = addField(details, "squad.first_name");
        lastName = addField(details, "squad.last_name");
        nickname = new UiTextField(ui);
        nickname.setFocusTraversal(false);
        nickname.setTextFieldListener((field, character) -> {
            if ((character == '\r' || character == '\n') && getStage() != null) {
                getStage().setKeyboardFocus(this);
            }
        });
        nickname.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                var identity = member == null ? null : member.personalData();
                if (identity != null) {
                    rename.accept(member, nickname.getText());
                }
            }
        });
        addField(details, "squad.nickname", nickname).height(28f);
        height = addField(details, "squad.height");
        width = addField(details, "squad.width");
        getContentTable().add(details).growX().minWidth(270f);
    }

    public void setMember(Unit member) {
        if (this.member != member) {
            if (getStage() != null && getStage().getKeyboardFocus() == nickname) {
                getStage().setKeyboardFocus(this);
            }
            this.member = member;
            updateLanguage();
        }
    }

    @Override
    protected void updateLanguage() {
        var localization = translations;
        getTitleLabel().setText(localization.get("unit.card"));
        captions.forEach((key, label) -> label.setText(localization.get(key)));
        var species = member == null ? null : member.species();
        var identity = member == null ? null : member.personalData();
        var appearance = member == null ? null : member.appearance();
        race.setText(species == null ? "-" : localization.get(species.race().name()));
        sex.setText(species == null ? "-" : localization.get(species.sex().name()));
        firstName.setText(identity == null ? "-" : display(identity.firstName()));
        lastName.setText(identity == null ? "-" : display(identity.lastName()));
        nickname.setDisabled(identity == null);
        nickname.setText(identity == null ? "" : identity.nickname());
        height.setText(appearance == null ? "-" : appearance.height() + "%");
        width.setText(appearance == null ? "-" : appearance.width() + "%");
    }

    private UiLabel addField(Table details, String key) {
        var value = new UiLabel("", ui.fonts().primary(), ui.palette().text);
        addField(details, key, value);
        return value;
    }

    private <T extends Actor> Cell<T> addField(Table details, String key, T value) {
        var palette = ui.palette();
        var font = ui.fonts().primary();
        var caption = new UiLabel("", font, palette.mutedText);
        captions.put(key, caption);
        details.add(caption).padRight(16f);
        var cell = details.add(value).growX();
        cell.row();
        return cell;
    }

    private static String display(String value) {
        return value.isBlank() ? "-" : value;
    }
}
