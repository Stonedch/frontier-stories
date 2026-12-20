package frontierstories.client.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.simulation.TileFragment;

import java.io.IOException;
import java.util.UUID;

import static frontierstories.client.localization.Localization.text;

final class CreateFragmentWindow extends ModalWindow {
    private final TextField key;

    CreateFragmentWindow(UiStage stage, TileFragment.Draft draft) {
        super(stage, 350, text("fragment.create"));
        var theme = stage.theme();
        key = new TextField("", theme.textField);
        var name = new TextField("", theme.textField);
        var status = new UiLabel("", theme.title, Align.left);
        content.top().defaults().growX().space(6);
        content.add(new UiLabel(text("fragment.key"), theme.label, Align.left)).row();
        content.add(key).height(34).row();
        content.add(new UiLabel(text("fragment.name"), theme.label, Align.left)).row();
        content.add(name).height(34).row();
        content.add(status).height(22).row();
        content.add(new UiButton(text("fragment.save"), theme.primary, () -> {
            if (key.getText().isBlank()) {
                status.setText(text("fragment.missingKey"));
                stage.setKeyboardFocus(key);
                return;
            }
            var file = FragmentWindow.DIRECTORY.resolve(UUID.randomUUID() + ".json");
            try {
                draft.save(file, key.getText(), name.getText());
                requestClose();
            } catch (IOException error) {
                Gdx.app.error("CreateFragmentWindow", file.toString(), error);
                status.setText(text("fragment.saveError"));
            }
        })).height(34);
    }

    @Override
    public void open() {
        super.open();
        stage.setKeyboardFocus(key);
    }
}
