package frontierstories.client.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.simulation.TileTemplate;

import java.io.IOException;
import java.util.UUID;

import static frontierstories.client.localization.Localization.text;

final class CreateTemplateWindow extends ModalWindow {
    private final TextField key;

    CreateTemplateWindow(UiStage stage, TileTemplate.Draft draft) {
        super(stage, 350, text("template.create"));
        var theme = stage.theme();
        key = new TextField("", theme.textField);
        var name = new TextField("", theme.textField);
        var status = new UiLabel("", theme.title, Align.left);
        content.top().defaults().growX().space(6);
        content.add(new UiLabel(text("template.key"), theme.label, Align.left)).row();
        content.add(key).height(34).row();
        content.add(new UiLabel(text("template.name"), theme.label, Align.left)).row();
        content.add(name).height(34).row();
        content.add(status).height(22).row();
        content.add(new UiButton(text("template.save"), theme.primary, () -> {
            if (key.getText().isBlank()) {
                status.setText(text("template.missingKey"));
                stage.setKeyboardFocus(key);
                return;
            }
            var file = TemplateWindow.DIRECTORY.resolve(UUID.randomUUID() + ".json");
            try {
                draft.save(file, key.getText(), name.getText());
                requestClose();
            } catch (IOException error) {
                Gdx.app.error("CreateTemplateWindow", file.toString(), error);
                status.setText(text("template.saveError"));
            }
        })).height(34);
    }

    @Override
    public void open() {
        super.open();
        stage.setKeyboardFocus(key);
    }
}
