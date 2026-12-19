package frontierstories.client.ui.components;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.InputActions;
import frontierstories.client.input.InputService;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.presentation.systems.sprites.BodySpriteSystem;
import frontierstories.client.presentation.systems.sprites.PortraitComponent;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.common.components.NameComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;

import java.util.ArrayList;
import java.util.List;

public final class SquadBar extends WidgetGroup {
    private static final float WIDTH = 140;

    private static final float HEIGHT = 30;

    private static final float GAP = 2;

    private static final long DOUBLE_PRESS_NANOS = 400_000_000L;

    private final SpriteRegistry sprites;

    private final Camera camera;

    private final UiTheme theme;

    private final Button.ButtonStyle primaryStyle;

    private final Button.ButtonStyle secondaryStyle;

    private final Label.LabelStyle primaryName;

    private final List<Entity> visible = new ArrayList<>();

    private final List<Card> cards = new ArrayList<>();

    private final SquadSelection selection;

    private final InputService input;

    private Entity lastHotkeyMember;

    private long lastHotkeyTime;

    public SquadBar(UiTheme theme, SpriteRegistry sprites, Camera camera,
                    InputService input, SquadSelection selection) {
        this.selection = selection;
        this.input = input;
        this.sprites = sprites;
        this.camera = camera;
        this.theme = theme;
        primaryStyle = new Button.ButtonStyle(theme.accent);
        primaryStyle.up = null;
        primaryName = new Label.LabelStyle(theme.smallLabel.font, theme.accent.checkedFontColor);
        secondaryStyle = new Button.ButtonStyle(theme.primary);
        secondaryStyle.up = null;
        secondaryStyle.checked = theme.accent.up;
        secondaryStyle.checkedOver = theme.accent.over;
        setTouchable(Touchable.childrenOnly);
        setTransform(false);
    }

    @Override
    public void layout() {
        if (cards.isEmpty()) return;
        int rows = Math.max(1, (int) ((getHeight() + GAP) / (HEIGHT + GAP)));
        int columns = (cards.size() + rows - 1) / rows;
        float width = Math.min(WIDTH, Math.max(0, (getWidth() + GAP) / columns - GAP));
        for (int i = 0; i < cards.size(); i++) {
            float x = (i / rows) * (width + GAP);
            float y = getHeight() - HEIGHT - (i % rows) * (HEIGHT + GAP);
            cards.get(i).button().setBounds(x, y, width, HEIGHT);
        }
    }

    @Override
    public void act(float delta) {
        int step = input.isJustPressed(InputActions.SQUAD_PREVIOUS) ? -1
            : input.isJustPressed(InputActions.SQUAD_NEXT) ? 1 : 0;
        boolean switchSquad = step != 0 && input.isPressed(InputActions.SQUAD_SWITCH);
        if (switchSquad) selection.cycleSquad(step);
        selection.roster().collectMembers(selection.active(), visible);
        boolean rebuild = cards.size() != visible.size();
        for (int i = 0; !rebuild && i < cards.size(); i++) {
            rebuild = cards.get(i).member() != visible.get(i);
        }
        if (rebuild) {
            lastHotkeyMember = null;
            clearChildren();
            cards.clear();
            selection.retain(visible);
            for (var member : visible) {
                var card = createCard(member);
                cards.add(card);
                addActor(card.button());
            }
            invalidateHierarchy();
        }
        if (input.isJustPressed(InputActions.SQUAD_ALL)) {
            lastHotkeyMember = null;
            selection.toggleAll(visible);
        } else if (step != 0) {
            lastHotkeyMember = null;
            if (!switchSquad) selection.cycle(visible, step);
        } else {
            int count = Math.min(visible.size(), InputActions.SQUAD_MEMBERS.size());
            for (int i = 0; i < count; i++) {
                if (!input.isJustPressed(InputActions.SQUAD_MEMBERS.get(i))) continue;
                var member = visible.get(i);
                long now = System.nanoTime();
                boolean twice = member == lastHotkeyMember && now - lastHotkeyTime < DOUBLE_PRESS_NANOS;
                select(member, twice);
                lastHotkeyMember = twice ? null : member;
                lastHotkeyTime = now;
            }
        }
        var primary = selection.primary();
        for (var card : cards) {
            boolean focused = card.member() == primary;
            var style = focused ? primaryStyle : secondaryStyle;
            if (card.button().getStyle() != style) {
                card.button().setStyle(style);
                card.name().setStyle(focused ? primaryName : theme.smallLabel);
            }
            var name = card.member().get(NameComponent.class);
            card.name().setText(name == null ? "" : Localization.displayName(name.nickname()));
            card.button().setChecked(selection.members().contains(card.member()));
        }
        super.act(delta);
    }

    private void select(Entity member, boolean centerCamera) {
        selection.select(member, input.isPressed(InputActions.SQUAD_MULTI));
        if (!centerCamera) return;
        var transform = member.get(TransformComponent.class);
        if (transform != null) {
            camera.position.set(transform.x(), transform.y(), camera.position.z);
            camera.update();
        }
    }

    private Card createCard(Entity member) {
        var button = new Button(secondaryStyle);
        button.setProgrammaticChangeEvents(false);
        button.pad(2);
        var portrait = new Actor() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                var head = member.get(PortraitComponent.class);
                var sprite = head == null ? BodySpriteSystem.renderedSprite(member) : head.sprite();
                if (sprite == null) return;
                float color = batch.getPackedColor();
                for (var layer : sprite.layers()) {
                    var frame = sprites.frame(layer.sprite(), TransformComponent.Direction.SOUTH);
                    int rgb = layer.rgb();
                    batch.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f,
                        parentAlpha * theme.opacity);
                    if (head != null) {
                        // The face is centered at (15.5, 6.5) in the 32px south-facing frame.
                        int top = frame.getRegionY() - (frame.isFlipY() ? frame.getRegionHeight() : 0);
                        batch.draw(frame.getTexture(), getX(), getY(), getWidth(), getHeight(),
                            frame.getRegionX() + 9, top, 13, 13, false, false);
                    } else {
                        batch.draw(frame, getX(), getY() + getHeight(), getWidth(), -getHeight());
                    }
                }
                batch.setPackedColor(color);
            }
        };
        portrait.setTouchable(Touchable.disabled);
        button.add(portrait).size(26).padRight(6);
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                lastHotkeyMember = null;
                select(member, getTapCount() == 2);
            }
        });
        var name = new UiLabel("", theme.smallLabel, Align.left);
        name.setEllipsis(true);
        name.setTouchable(Touchable.disabled);
        button.add(name).minWidth(0).growX().padRight(8);
        return new Card(member, button, name);
    }

    private record Card(Entity member, Button button, UiLabel name) { }
}
