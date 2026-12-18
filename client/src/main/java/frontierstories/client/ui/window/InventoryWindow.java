package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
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

public final class InventoryWindow extends ModalWindow {
    private final SquadSelection selection;

    private final InventorySystem inventory;

    private Entity unit;

    private InventoryComponent carried;

    private EquipmentComponent equipment;

    private record StackKey(ItemComponent item, EquippableComponent equippable) { }

    private Map<StackKey, List<Entity>> nearby = Map.of();

    private float elapsed;

    public InventoryWindow(UiStage stage, SquadSelection selection, InventorySystem inventory) {
        super(stage, 400, text("inventory.title"));
        this.selection = selection;
        this.inventory = inventory;
        content.top();
    }

    public boolean available() {
        var selected = selection.primary();
        return selected != null && selection.inActiveSquad(selected)
            && selected.get(InventoryComponent.class) != null && selected.get(TransformComponent.class) != null;
    }

    @Override
    public void open() {
        if (!available()) return;
        refresh("");
        super.open();
    }

    @Override
    public void act(float delta) {
        if (!available()) {
            requestClose();
            return;
        }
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
        content.clearChildren();
        if (equipment != null) {
            content.add(handsRow()).growX().height(28).row();
            content.add(new Divider(stage.theme())).growX().height(1).pad(8, 0, 8, 0).row();
        }
        content.add(panel(group(carried.items()), true)).growX().row();
        content.add(new Divider(stage.theme())).growX().height(1).pad(8, 0, 8, 0).row();
        content.add(panel(nearby, false)).growX().row();
        if (!message.isEmpty()) {
            var status = new UiLabel(message, stage.theme().smallLabel, Align.left);
            status.setWrap(true);
            content.add(status).growX().padTop(4).row();
        }
        content.invalidateHierarchy();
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
