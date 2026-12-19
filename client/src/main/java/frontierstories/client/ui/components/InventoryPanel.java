package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.common.components.EquipmentComponent;
import frontierstories.common.components.EquippableComponent;
import frontierstories.common.components.InventoryComponent;
import frontierstories.common.components.ItemComponent;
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

    private final Table pack = new Table();

    private final Table ground = new Table();

    private final SquadSelection selection;

    private final InventorySystem inventory;

    private Entity unit;

    private InventoryComponent carried;

    private EquipmentComponent equipment;

    private record StackKey(ItemComponent item, EquippableComponent equippable) { }

    private Map<StackKey, List<Entity>> nearby = Map.of();

    private float elapsed;

    public InventoryPanel(UiStage stage, SquadSelection selection, InventorySystem inventory) {
        this.stage = stage;
        this.selection = selection;
        this.inventory = inventory;
        add(column(pack)).width(400).bottom().spaceRight(6);
        add(column(ground)).width(320).bottom();
    }

    private Table column(Table content) {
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
        column.add(scroll).growX().maxHeight(280);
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
        if (!available()) return;
        if (unit != selection.primary() || carried != unit.get(InventoryComponent.class)
                || equipment != unit.get(EquipmentComponent.class)) refresh("");
        super.act(delta);
        elapsed += delta;
        if (elapsed < 0.2f) return;
        elapsed = 0;
        if (!nearby.equals(group(inventory.nearby(unit)))) refresh("");
    }

    private void refresh(String message) {
        unit = selection.primary();
        carried = unit.get(InventoryComponent.class);
        equipment = unit.get(EquipmentComponent.class);
        nearby = group(inventory.nearby(unit));
        pack.clearChildren();
        ground.clearChildren();
        if (equipment != null) {
            pack.add(handsRow()).growX().height(28).row();
            pack.add(new Divider(stage.theme())).growX().height(1).pad(8, 0, 8, 0).row();
        }
        pack.add(panel(group(carried.items()), true)).growX().row();
        ground.add(panel(nearby, false)).growX().row();
        if (!message.isEmpty()) {
            var status = new UiLabel(message, stage.theme().smallLabel, Align.left);
            status.setWrap(true);
            pack.add(status).growX().padTop(4).row();
        }
        pack.invalidateHierarchy();
        ground.invalidateHierarchy();
    }

    private Table handsRow() {
        var theme = stage.theme();
        var row = new Table();
        row.add(new UiLabel(text("inventory.hands"), theme.title, Align.left)).padRight(12);
        var held = equipment.hands();
        var name = held == null ? text("inventory.emptyHands") : held.get(ItemComponent.class).name();
        var label = new UiLabel(name, theme.smallLabel, Align.left);
        label.setEllipsis(true);
        row.add(label).minWidth(0).growX();
        if (held != null) {
            String weight = Localization.format("inventory.weight", kilos(EquipmentComponent.weight(unit)));
            row.add(new UiLabel(weight, theme.smallLabel, Align.right)).padRight(8);
            row.add(new UiButton(text("inventory.unequip"), theme.primary, () -> {
                inventory.unequip(unit);
                refresh("");
            })).size(104, 26);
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

    private Table panel(Map<StackKey, List<Entity>> items, boolean pack) {
        var theme = stage.theme();
        var panel = new Table();
        long grams = pack ? EquipmentComponent.weight(unit) : 0;
        for (var stack : items.values()) grams += InventoryComponent.weight(stack);
        var heading = new Table();
        String title = text(pack ? "inventory.carried" : "inventory.ground");
        heading.add(new UiLabel(title, theme.title, Align.left)).expandX().left();
        String weight = pack ? Localization.format("inventory.load", kilos(grams), kilos(carried.capacityGrams()))
            : Localization.format("inventory.weight", kilos(grams));
        heading.add(new UiLabel(weight, theme.smallLabel, Align.right));
        panel.add(heading).growX().height(26).row();
        if (!pack && !items.isEmpty()) {
            heading.add(new UiButton(text("inventory.takeAll"), theme.accent, this::takeAll)).size(86, 26).padLeft(8);
        }
        for (var entry : items.entrySet()) {
            panel.add(row(entry.getKey().item(), entry.getValue(), pack)).growX().height(26).padTop(3).row();
        }
        if (items.isEmpty()) {
            String key = pack ? "inventory.empty" : "inventory.noLoot";
            panel.add(new UiLabel(text(key), theme.smallLabel, Align.center)).growX().height(22).row();
        }
        return panel;
    }

    private Table row(ItemComponent item, List<Entity> stack, boolean pack) {
        var theme = stage.theme();
        var row = new Table();
        var label = new UiLabel(item.name() + " x" + stack.size(), theme.smallLabel, Align.left);
        label.setEllipsis(true);
        row.add(label).minWidth(0).growX();
        String weight = Localization.format("inventory.weight", kilos(InventoryComponent.weight(stack)));
        row.add(new UiLabel(weight, theme.smallLabel, Align.right)).padRight(8);
        if (pack && equipment != null && EquippableComponent.fits(stack.getFirst(), EquipmentComponent.Slot.HANDS)) {
            row.add(new UiButton(text("inventory.equip"), theme.accent, () -> {
                inventory.equip(unit, stack.getFirst());
                refresh("");
            })).size(66, 26).padRight(4);
        }
        String action = text(pack ? "inventory.drop" : "inventory.take");
        Runnable one = () -> transfer(List.of(stack.getFirst()), pack);
        row.add(new UiButton(action, theme.primary, one)).size(58, 26);
        Runnable all = () -> transfer(stack, pack);
        row.add(new UiButton(text("inventory.all"), theme.primary, all)).size(42, 26).padLeft(4);
        return row;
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
