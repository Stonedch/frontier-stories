package frontierstories.client.ui.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.kit.UiSelector;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.Identifier;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.prototypes.PrototypeRegistry.FactionPrototype;
import frontierstories.common.simulation.GameState;

import static frontierstories.client.localization.Localization.text;
import static frontierstories.client.localization.Localization.textOrDefault;

public final class FactionsWindow extends ModalWindow {
    private final GameState state;

    private final PrototypeRegistry prototypes;

    private final Table relations = new Table();

    private Identifier selected = FactionPrototype.PLAYER;

    private final TextField name;

    private final String defaultName;

    public FactionsWindow(UiStage stage, GameState state, PrototypeRegistry prototypes) {
        super(stage, 560, text("factions.title"));
        this.state = state;
        this.prototypes = prototypes;
        var theme = stage.theme();
        defaultName = textOrDefault("factions.player", prototypes.faction(FactionPrototype.PLAYER).name());
        name = new TextField("", theme.textField);
        name.setProgrammaticChangeEvents(true);
        var apply = new UiButton(text("settings.apply"), theme.primary, () -> {
            var value = name.getText().strip();
            if (value.isEmpty()) return;
            state.factionName = value;
            name.setText(state.factionName);
            refreshRelations();
        });
        name.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                apply.setDisabled(name.getText().isBlank());
            }
        });
        content.top();
        content.defaults().space(8);
        content.add(new UiLabel(text("factions.name"), theme.title, Align.left)).colspan(2).growX().row();
        content.add(name).growX().height(34);
        content.add(apply).size(120, 34).row();
        content.add(new Image(theme.divider)).colspan(2).growX().height(1).padTop(8).row();
        content.add(relations).colspan(2).growX().row();
    }

    private String factionName(Identifier id) {
        if (!id.equals(FactionPrototype.PLAYER)) return prototypes.faction(id).name();
        return state.factionName == null ? defaultName : state.factionName;
    }

    private void refreshRelations() {
        var theme = stage.theme();
        var ids = prototypes.factionIds();
        var source = new UiSelector<>(theme, ids, selected, this::factionName);
        var rows = new Table();
        source.onChange(() -> {
            selected = source.value();
            fillRows(rows);
        });
        relations.clearChildren();
        relations.add(new UiLabel(text("factions.source"), theme.title, Align.left)).padRight(12);
        relations.add(source).minWidth(0).prefWidth(0).growX().height(34).row();
        relations.add(rows).colspan(2).growX().padTop(12).row();
        fillRows(rows);
    }

    private void fillRows(Table rows) {
        var theme = stage.theme();
        var faction = prototypes.faction(selected);
        rows.clearChildren();
        rows.add(new UiLabel(text("factions.target"), theme.title, Align.left)).growX();
        rows.add(new UiLabel("-100", theme.smallLabel, Align.left)).width(80);
        rows.add(new UiLabel("0", theme.smallLabel, Align.center)).width(40);
        rows.add(new UiLabel("+100", theme.smallLabel, Align.right)).width(80);
        rows.add(new UiLabel(text("factions.score"), theme.smallLabel, Align.right)).width(98).row();
        for (var target : prototypes.factionIds()) {
            if (target.equals(selected)) continue;
            int score = faction.relationTo(target);
            var label = new UiLabel(factionName(target), theme.label, Align.left);
            label.setEllipsis(true);
            rows.add(new Image(theme.divider)).colspan(5).growX().height(1).row();
            rows.add(label).minWidth(0).prefWidth(0).growX().height(38).padRight(10);
            var track = new Table();
            track.setBackground(theme.progress.background);
            var color = score < 0 ? "D76B55" : "79B88A";
            track.add().width(100 + Math.min(score, 0));
            if (score < 0) track.add(new Image(theme.swatch(color))).size(-score, 8);
            track.add(new Image(theme.swatch("E2D6BA"))).size(1, 12);
            if (score > 0) track.add(new Image(theme.swatch(color))).size(score, 8);
            track.add().width(100 - Math.max(score, 0));
            rows.add(track).colspan(3).size(201, 12);
            var value = new UiLabel(score > 0 ? "+" + score : Integer.toString(score), theme.label, Align.right);
            if (score != 0) value.setColor(Color.valueOf(color));
            rows.add(value).width(98).row();
        }
    }

    @Override
    public void open() {
        name.setText(factionName(FactionPrototype.PLAYER));
        refreshRelations();
        super.open();
    }
}
