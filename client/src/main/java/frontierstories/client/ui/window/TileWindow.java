package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.DeveloperInput;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.Identifier;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.LinkedHashMap;
import java.util.Map;

import static frontierstories.client.localization.Localization.text;

public final class TileWindow extends ModalWindow {
    private final DeveloperInput tools;

    private final Map<Identifier, UiButton> buttons = new LinkedHashMap<>();

    private final UiButton erase;

    public TileWindow(UiStage stage, DeveloperInput tools) {
        super(stage, 330, text("developer.tiles"));
        this.tools = tools;
        var theme = stage.theme();
        content.top().defaults().space(6);
        content.add(new UiLabel(text("developer.painting"), theme.title, Align.left)).colspan(2).height(24).row();
        for (var tile : tools.tiles()) {
            var id = tile.id();
            var button = new UiButton(id.path(), theme.accent, () -> tools.toggleTile(id));
            button.setProgrammaticChangeEvents(false);
            buttons.put(id, button);
            content.add(new Image(tools.preview(id, new Cell(0, 0)))).size(32);
            content.add(button).growX().height(36).row();
        }
        erase = new UiButton(text("developer.erase"), theme.warning, tools::toggleErase);
        erase.setProgrammaticChangeEvents(false);
        content.add(erase).colspan(2).growX().height(34);
    }

    @Override
    public void open() {
        if (!tools.tiling()) tools.cancel();
        super.open();
    }

    @Override
    public void act(float delta) {
        buttons.forEach((id, button) -> button.setChecked(id.equals(tools.tile())));
        erase.setChecked(tools.erasing());
        super.act(delta);
    }

    @Override
    public void requestClose() {
        if (tools.tiling()) tools.cancel();
        super.requestClose();
    }
}
