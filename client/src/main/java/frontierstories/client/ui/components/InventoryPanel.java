package frontierstories.client.ui.components;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.DragListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.common.components.EquipmentComponent;
import frontierstories.common.components.EquippableComponent;
import frontierstories.common.components.InventoryComponent;
import frontierstories.common.components.ItemComponent;
import frontierstories.common.components.SpriteComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.InventorySystem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static frontierstories.client.localization.Localization.text;

public final class InventoryPanel extends Table {
    private final UiStage stage;

    private final SpriteRegistry sprites;

    private final Table menu = new Table();

    private final InputListener dismiss = new InputListener() {
        @Override
        public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
            if (!event.getTarget().isDescendantOf(menu)) closeMenu();
            return false;
        }
    };

    private Table selected;

    private enum Location {
        PACK(null), GROUND(null), HANDS(EquipmentComponent.Slot.HANDS), FEET(EquipmentComponent.Slot.FEET),
        UNIFORM(EquipmentComponent.Slot.UNIFORM), GLOVES(EquipmentComponent.Slot.GLOVES), HEAD(EquipmentComponent.Slot.HEAD),
        OUTER_CLOTHING(EquipmentComponent.Slot.OUTER_CLOTHING);

        private final EquipmentComponent.Slot slot;

        Location(EquipmentComponent.Slot slot) { this.slot = slot; }
    }

    private Stack dragIcon;

    private Table hands;

    private Table feet;

    private Table uniform;

    private Table gloves;

    private Table head;

    private Table outerClothing;

    private final Table packColumn;

    private final Table groundColumn;

    private final Cell<Table> groundCell;

    private final Table pack = new Table();

    private final Table ground = new Table();

    private final Table packHeader = new Table();

    private final Table groundHeader = new Table();

    private final SquadSelection selection;

    private final InventorySystem inventory;

    private Entity unit;

    private InventoryComponent carried;

    private EquipmentComponent equipment;

    private record StackKey(ItemComponent item, EquippableComponent equippable) { }

    private Map<StackKey, List<Entity>> nearby = Map.of();

    private float elapsed;

    public InventoryPanel(UiStage stage, SquadSelection selection, InventorySystem inventory, SpriteRegistry sprites) {
        this.stage = stage;
        this.sprites = sprites;
        this.selection = selection;
        this.inventory = inventory;
        menu.setBackground(stage.theme().panel);
        menu.setTouchable(Touchable.enabled);
        menu.pad(6);
        menu.defaults().size(128, 28).space(4);
        packColumn = column(packHeader, pack);
        add(packColumn).width(356).bottom();
        groundColumn = column(groundHeader, ground);
        groundCell = add((Table) null).bottom();
    }

    private Table column(Table header, Table content) {
        var column = new Table();
        column.setBackground(stage.theme().panel);
        column.setTouchable(Touchable.enabled);
        column.pad(16);
        content.top();
        var scroll = new ScrollPane(content, stage.theme().scrollPane);
        scroll.setScrollingDisabled(true, false);
        scroll.setOverscroll(false, false);
        scroll.setFadeScrollBars(false);
        scroll.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer == -1) stage.setScrollFocus(scroll);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                if (pointer == -1 && stage.getScrollFocus() == scroll
                        && (toActor == null || !toActor.isDescendantOf(scroll))) {
                    stage.setScrollFocus(null);
                }
            }
        });
        column.add(header).growX().row();
        column.add(scroll).growX().maxHeight(224);
        return column;
    }

    public boolean available() {
        var selected = selection.primary();
        return selected != null && selection.inActiveSquad(selected)
            && selected.get(InventoryComponent.class) != null && selected.get(TransformComponent.class) != null;
    }

    void refresh() {
        refresh("");
    }

    @Override
    public void act(float delta) {
        if (stage.hasModal()) close();
        if (!available()) return;
        if (unit != selection.primary() || carried != unit.get(InventoryComponent.class)
                || equipment != unit.get(EquipmentComponent.class)) refresh("");
        super.act(delta);
        elapsed += delta;
        if (elapsed < 0.2f || dragIcon != null) return;
        elapsed = 0;
        if (!nearby.equals(group(inventory.nearby(unit)))) refresh("");
    }

    private void refresh(String message) {
        close();
        selected = null;
        unit = selection.primary();
        carried = unit.get(InventoryComponent.class);
        equipment = unit.get(EquipmentComponent.class);
        nearby = group(inventory.nearby(unit));
        pack.clearChildren();
        ground.clearChildren();
        packHeader.clearChildren();
        groundHeader.clearChildren();
        hands = equipment == null ? null : equipmentRow(Location.HANDS);
        feet = equipment == null ? null : equipmentRow(Location.FEET);
        uniform = equipment == null ? null : equipmentRow(Location.UNIFORM);
        gloves = equipment == null ? null : equipmentRow(Location.GLOVES);
        head = equipment == null ? null : equipmentRow(Location.HEAD);
        outerClothing = equipment == null ? null : equipmentRow(Location.OUTER_CLOTHING);
        if (hands != null) {
            packHeader.add(hands).growX().height(28).row();
            packHeader.add(head).growX().height(28).row();
            packHeader.add(outerClothing).growX().height(28).row();
            packHeader.add(uniform).growX().height(28).row();
            packHeader.add(gloves).growX().height(28).row();
            packHeader.add(feet).growX().height(28).row();
            packHeader.add(new Divider(stage.theme())).growX().height(1).pad(8, 0, 8, 0).row();
        }
        showGround(!nearby.isEmpty());
        fill(nearby, false);
        long weight = fill(group(carried.items()), true);
        packHeader.add(loadBar((float) weight / carried.capacityGrams(), !message.isEmpty()))
            .growX().height(8).pad(4, 0, 6, 0).row();
        if (!message.isEmpty()) {
            var status = new UiLabel(message, stage.theme().smallLabel, Align.left);
            status.setWrap(true);
            packHeader.add(status).growX().padBottom(4).row();
        }
        pack.invalidateHierarchy();
        ground.invalidateHierarchy();
    }

    private Table equipmentRow(Location location) {
        var theme = stage.theme();
        var row = new Table();
        row.setTouchable(Touchable.enabled);
        var title = text(switch (location.slot) {
            case HANDS -> "inventory.hands";
            case FEET -> "inventory.feet";
            case UNIFORM -> "inventory.uniform";
            case GLOVES -> "inventory.gloves";
            case HEAD -> "inventory.head";
            case OUTER_CLOTHING -> "inventory.outerClothing";
        });
        row.add(new UiLabel(title, theme.title, Align.left)).padRight(12);
        var held = equipment.item(location.slot);
        if (held != null) row.add(icon(held)).size(26).padRight(6);
        var name = held == null ? text("inventory.emptyHands") : Localization.itemName(held.get(ItemComponent.class).name());
        var label = new UiLabel(name, theme.label, Align.left);
        label.setEllipsis(true);
        row.add(label).minWidth(0).growX();
        if (held != null) {
            draggable(row, List.of(held), location);
            String weight = Localization.format("inventory.weight", kilos(held.get(ItemComponent.class).weightGrams()));
            row.add(new UiLabel(weight, theme.smallLabel, Align.right)).padRight(8);
            row.add(new UiButton(text("inventory.unequip"), theme.primary, () -> {
                inventory.unequip(unit, location.slot);
                refresh("");
            })).size(84, 26);
        }
        return row;
    }

    private Map<StackKey, List<Entity>> group(List<Entity> items) {
        var groups = new LinkedHashMap<StackKey, List<Entity>>();
        for (var item : items) {
            var key = new StackKey(item.get(ItemComponent.class), item.get(EquippableComponent.class));
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(item);
        }
        return groups;
    }

    private String kilos(long grams) {
        return BigDecimal.valueOf(grams, 3).stripTrailingZeros().toPlainString();
    }

    private ProgressBar loadBar(float fraction, boolean full) {
        var theme = stage.theme();
        var style = new ProgressBar.ProgressBarStyle(theme.progress);
        if (fraction >= 0.8f) {
            style.knobBefore = theme.swatch(stage.settings().color(fraction >= 1 ? "danger" : "highlight"));
            style.knobBefore.setMinHeight(8);
        }
        var bar = new ProgressBar(0, 1, 0.001f, false, style);
        bar.setValue(fraction);
        if (full) {
            var warning = new ProgressBar.ProgressBarStyle(style);
            warning.background = theme.swatch(stage.settings().color("danger"));
            warning.background.setMinHeight(8);
            warning.knobBefore = warning.background;
            bar.setStyle(warning);
            bar.addAction(Actions.sequence(Actions.delay(0.45f), Actions.run(() -> bar.setStyle(style))));
        }
        return bar;
    }

    private long fill(Map<StackKey, List<Entity>> items, boolean pack) {
        var theme = stage.theme();
        var panel = pack ? this.pack : ground;
        long grams = pack ? EquipmentComponent.weight(unit) : 0;
        for (var stack : items.values()) grams += InventoryComponent.weight(stack);
        var heading = new Table();
        if (pack) heading.add().expandX();
        else heading.add(new UiLabel(text("inventory.ground"), theme.title, Align.left)).expandX().left();
        String weight = pack ? Localization.format("inventory.load", kilos(grams), kilos(carried.capacityGrams()))
            : Localization.format("inventory.weight", kilos(grams));
        heading.add(new UiLabel(weight, theme.smallLabel, Align.right));
        var header = pack ? packHeader : groundHeader;
        header.add(heading).growX().height(26).row();
        if (!pack && !items.isEmpty()) {
            heading.add(new UiButton(text("inventory.takeAll"), theme.accent, this::takeAll)).size(86, 26).padLeft(8);
        }
        for (var entry : items.entrySet()) {
            panel.add(row(entry.getKey().item(), entry.getValue(), pack)).growX().height(32).row();
        }
        if (items.isEmpty()) {
            String key = pack ? "inventory.empty" : "inventory.noLoot";
            panel.add(new UiLabel(text(key), theme.smallLabel, Align.center)).growX().height(22).row();
        }
        return grams;
    }

    private Stack icon(Entity item) {
        var icon = new Stack();
        var sprite = item.get(SpriteComponent.class);
        if (sprite == null) return icon;
        for (var layer : sprite.layers()) {
            var frame = new TextureRegion(sprites.frame(layer.sprite(), TransformComponent.Direction.SOUTH));
            if (frame.isFlipY()) frame.flip(false, true);
            var image = new Image(frame);
            image.setScaling(Scaling.fit);
            int rgb = layer.rgb();
            image.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1);
            icon.add(image);
        }
        return icon;
    }

    private Table row(ItemComponent item, List<Entity> stack, boolean pack) {
        var theme = stage.theme();
        var row = new Table();
        row.setTouchable(Touchable.enabled);
        row.pad(0, 4, 0, 6);
        row.add(icon(stack.getFirst())).size(28).padRight(6);
        var label = new UiLabel(Localization.itemName(item.name()), theme.label, Align.left);
        label.setEllipsis(true);
        row.add(label).minWidth(0).growX();
        String weight = Localization.format("inventory.weight", kilos(item.weightGrams()));
        String amount = stack.size() > 1 ? weight + " x" + stack.size() : weight;
        row.add(new UiLabel(amount, theme.label, Align.right)).padLeft(6);
        draggable(row, stack, pack ? Location.PACK : Location.GROUND);
        row.addListener(new ClickListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer == -1 && row != selected) row.setBackground(theme.header);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                if (pointer == -1 && row != selected && (toActor == null || !toActor.isDescendantOf(row))) {
                    row.setBackground((Drawable) null);
                }
            }

            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (shiftPressed()) {
                    transfer(stack, pack);
                } else if (getTapCount() == 2) {
                    transfer(List.of(stack.getFirst()), pack);
                } else {
                    select(row);
                }
            }
        });
        row.addListener(new ClickListener(Input.Buttons.RIGHT) {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                select(row);
                showMenu(event, stack, pack);
            }
        });
        return row;
    }

    private void select(Table row) {
        if (selected != null) selected.setBackground((Drawable) null);
        selected = row;
        row.setBackground(stage.theme().accent.checked);
    }

    private void showMenu(InputEvent event, List<Entity> stack, boolean pack) {
        closeMenu();
        menu.clearChildren();
        var theme = stage.theme();
        if (pack && equipment != null && stack.getFirst().get(EquippableComponent.class) != null) {
            menu.add(new UiButton(text("inventory.equip"), theme.accent, () -> {
                inventory.equip(unit, stack.getFirst());
                refresh("");
            })).row();
        }
        String action = text(pack ? "inventory.drop" : "inventory.take");
        menu.add(new UiButton(action, theme.primary, () -> transfer(List.of(stack.getFirst()), pack))).row();
        if (stack.size() > 1) {
            String all = text(pack ? "inventory.dropAll" : "inventory.takeAll");
            menu.add(new UiButton(all, theme.primary, () -> transfer(stack, pack))).row();
        }
        stage.addActor(menu);
        menu.pack();
        menu.setPosition(MathUtils.clamp(event.getStageX(), 0, stage.getWidth() - menu.getWidth()),
            MathUtils.clamp(event.getStageY() - menu.getHeight(), 0, stage.getHeight() - menu.getHeight()));
        stage.addCaptureListener(dismiss);
    }

    private void closeMenu() {
        if (menu.remove()) stage.removeCaptureListener(dismiss);
    }

    void close() {
        closeMenu();
        if (dragIcon == null) return;
        dragIcon.remove();
        dragIcon = null;
        if (nearby.isEmpty()) showGround(false);
    }

    private void showGround(boolean visible) {
        groundCell.setActor(visible ? groundColumn : null);
        groundCell.width(visible ? 320 : 0).padLeft(visible ? 6 : 0);
        invalidateHierarchy();
    }

    private boolean shiftPressed() {
        return Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
    }

    private void draggable(Table row, List<Entity> stack, Location source) {
        row.addListener(new DragListener() {
            @Override
            public void dragStart(InputEvent event, float x, float y, int pointer) {
                stage.cancelTouchFocusExcept(this, row);
                dragIcon = icon(stack.getFirst());
                dragIcon.setTouchable(Touchable.disabled);
                dragIcon.setSize(32, 32);
                stage.addActor(dragIcon);
                if (nearby.isEmpty()) showGround(true);
            }

            @Override
            public void drag(InputEvent event, float x, float y, int pointer) {
                if (dragIcon != null) dragIcon.setPosition(event.getStageX(), event.getStageY(), Align.center);
            }

            @Override
            public void dragStop(InputEvent event, float x, float y, int pointer) {
                if (dragIcon == null) return;
                var target = stage.hit(event.getStageX(), event.getStageY(), true);
                var destination = location(target);
                close();
                if (event.isTouchFocusCancel() || stage.hasModal() || selection.primary() != unit
                        || destination == null || destination == source) return;
                move(stack, source, destination);
            }
        });
    }

    private Location location(Actor target) {
        if (target == null) return null;
        if (hands != null && target.isDescendantOf(hands)) return Location.HANDS;
        if (feet != null && target.isDescendantOf(feet)) return Location.FEET;
        if (uniform != null && target.isDescendantOf(uniform)) return Location.UNIFORM;
        if (gloves != null && target.isDescendantOf(gloves)) return Location.GLOVES;
        if (head != null && target.isDescendantOf(head)) return Location.HEAD;
        if (outerClothing != null && target.isDescendantOf(outerClothing)) return Location.OUTER_CLOTHING;
        if (target.isDescendantOf(packColumn)) return Location.PACK;
        if (target.isDescendantOf(groundColumn)) return Location.GROUND;
        return null;
    }

    private void move(List<Entity> stack, Location source, Location destination) {
        var item = stack.getFirst();
        if (destination.slot != null) {
            if (!EquippableComponent.fits(item, destination.slot)) return;
            if (source == Location.GROUND && !inventory.take(unit, item)) {
                refresh(text("inventory.full"));
                return;
            }
            inventory.equip(unit, item);
            refresh();
        } else if (source.slot != null) {
            if (inventory.unequip(unit, source.slot) && destination == Location.GROUND) inventory.drop(unit, item);
            refresh();
        } else {
            transfer(shiftPressed() ? stack : List.of(item), source == Location.PACK);
        }
    }

    private void transfer(List<Entity> items, boolean pack) {
        boolean full = false;
        for (var item : items) {
            if (pack) inventory.drop(unit, item);
            else if (!inventory.take(unit, item)) full = true;
        }
        refresh(full ? text("inventory.full") : "");
    }

    private void takeAll() {
        var items = new ArrayList<Entity>();
        nearby.values().forEach(items::addAll);
        transfer(items, false);
    }
}
