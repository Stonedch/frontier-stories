package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiSelector;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.simulation.Scenario;

import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.text;

public final class ScenarioWindow extends ModalWindow {
    private static final float WIDTH = 340;

    public ScenarioWindow(UiStage stage, Consumer<Scenario> startGame) {
        super(stage, WIDTH, text("scenario.title"));
        var theme = stage.theme();
        boolean developerMode = stage.session().general().developerMode();
        var scenarios = Scenario.load().stream()
            .filter(scenario -> developerMode || !scenario.developerOnly()).toList();
        var picker = new UiSelector<>(theme, scenarios, scenarios.getFirst(), ScenarioWindow::name);
        content.top();
        var description = new UiLabel(description(picker.value()), theme.label, Align.left);
        description.setWrap(true);
        description.setWidth(WIDTH);
        if (scenarios.size() == 1) {
            content.add(new UiLabel(name(picker.value()), theme.title, Align.left)).growX().row();
        } else {
            picker.onChange(() -> description.setText(description(picker.value())));
            content.add(picker).minWidth(0).growX().height(36).row();
        }
        content.add(description).growX().padTop(8).row();

        var actions = new Table();
        actions.defaults().minWidth(0).prefWidth(0).growX().uniformX().height(36).space(6);
        actions.add(new UiButton(text("ui.cancel"), theme.primary, this::requestClose));
        actions.add(new UiButton(text("scenario.start"), theme.accent, () -> {
            requestClose();
            startGame.accept(picker.value());
        }));
        content.add(actions).growX().padTop(16);
    }

    private static String name(Scenario scenario) {
        return Localization.textOrDefault("scenario." + scenario.name() + ".name", scenario.name());
    }

    private static String description(Scenario scenario) {
        return Localization.textOrDefault("scenario." + scenario.name() + ".description", scenario.description());
    }

}
