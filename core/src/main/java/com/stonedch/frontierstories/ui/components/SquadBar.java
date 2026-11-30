package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.ecs.component.PersonalData;
import com.stonedch.frontierstories.ecs.system.SpriteRenderSystem;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

public final class SquadBar extends Table {
    private static final float CARD_WIDTH = 68f;
    private static final float CARD_HEIGHT = 72f;
    private static final float NAME_SCALE = 0.5f;
    private static final float NAME_GAP = 3f;
    private static final float GAP = 6f;
    private static final float MARGIN = 12f;

    private final Map<Entity, Card> cards = new LinkedHashMap<>();
    private final SpriteRenderSystem sprites;
    private final BiConsumer<Entity, Boolean> select;
    private List<Entity> members = List.of();
    private int columns;

    public SquadBar(SpriteRenderSystem sprites, BiConsumer<Entity, Boolean> select) {
        this.sprites = sprites;
        this.select = select;
        setFillParent(true);
        setTouchable(Touchable.childrenOnly);
        top().left().pad(MARGIN);
    }

    public void refresh(List<Entity> members, List<Entity> selected, float width) {
        int visibleColumns = Math.max(1, (int) ((width - 2f * MARGIN + GAP) / (CARD_WIDTH + GAP)));
        if (!this.members.equals(members) || columns != visibleColumns) {
            this.members = members;
            columns = visibleColumns;
            cards.keySet().retainAll(members);
            clearChildren();
            for (int index = 0; index < members.size(); index++) {
                if (index > 0 && index % columns == 0) {
                    row();
                }
                var card = cards.computeIfAbsent(members.get(index), this::createCard);
                add(card.layout()).width(CARD_WIDTH).space(GAP).top().left();
            }
        }
        cards.forEach((member, card) -> {
            card.button().setChecked(selected.contains(member));
            var name = member.get(PersonalData.class);
            card.label().setText(name == null ? "" : name.displayName());
        });
    }

    private Card createCard(Entity member) {
        var name = member.get(PersonalData.class);
        var font = UiFonts.getInstance().primary();
        var palette = SettingsLoader.getInstance().palette;
        var button = new UiButton("", font, palette, UiDrawables.getInstance());
        button.getStyle().checked = button.getStyle().down;
        button.setProgrammaticChangeEvents(false);
        button.pad(3f);
        button.clearChildren();

        var label = new UiLabel(name == null ? "" : name.displayName(), font, palette.text);
        label.setAlignment(Align.center);
        label.setEllipsis(true);
        label.setFontScale(NAME_SCALE);
        label.setTouchable(Touchable.disabled);
        var portrait = new Actor() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                sprites.drawFittedPortrait(batch, member, getX(), getY(), getWidth(), getHeight(), parentAlpha);
            }
        };
        portrait.setTouchable(Touchable.disabled);
        button.add(portrait).grow();
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                select.accept(member, getTapCount() == 2);
            }
        });
        var layout = new Table();
        layout.setTouchable(Touchable.childrenOnly);
        layout.add(button).size(CARD_WIDTH, CARD_HEIGHT).padBottom(NAME_GAP).row();
        layout.add(label).minWidth(0f).growX();
        return new Card(layout, button, label);
    }

    private record Card(Table layout, UiButton button, UiLabel label) {
    }
}
