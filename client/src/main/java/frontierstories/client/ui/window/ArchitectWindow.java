package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.input.SquadInput.AreaOrder;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.window.ModalWindow;

import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.text;

public final class ArchitectWindow extends ModalWindow {
    public ArchitectWindow(UiStage stage, Consumer<AreaOrder> select) {
        super(stage, 320, text("architect.title"));
        var theme = stage.theme();
        content.top().defaults().growX().space(8);
        var mine = new UiButton(text("architect.mineOre"), theme.accent, () -> {
            requestClose();
            select.accept(AreaOrder.MINE);
        });
        var cancel = new UiButton(text("architect.cancelOrders"), theme.warning, () -> {
            requestClose();
            select.accept(AreaOrder.CANCEL);
        });
        var options = new Table();
        var orders = new UiButton(text("architect.orders"), theme.primary, () -> {
            if (options.hasChildren()) options.clearChildren();
            else {
                options.add(mine).height(36).growX().row();
                options.add(cancel).height(36).growX().padTop(8).row();
            }
            invalidateHierarchy();
            float top = getTop();
            setHeight(getPrefHeight());
            setY(top - getHeight());
            fitToStage();
        });
        content.add(orders).height(36).row();
        content.add(options).growX();
    }
}
