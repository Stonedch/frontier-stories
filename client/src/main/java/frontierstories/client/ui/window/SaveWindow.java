package frontierstories.client.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ConfirmationWindow;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.simulation.GameState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.format;
import static frontierstories.client.localization.Localization.text;

public final class SaveWindow extends ModalWindow {
    private static final Path DIRECTORY = Path.of(System.getProperty("user.home"), ".frontier-stories", "saves");

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.systemDefault());

    private static final int SLOTS = 3;

    private static Path file(int index) {
        return DIRECTORY.resolve(index == 0 ? "quick.json" : "slot-" + index + ".json");
    }

    @FunctionalInterface
    public interface Writer {
        void save(Path path) throws IOException;
    }

    public record Actions(UiStage stage, Consumer<GameState> start, Writer writer) {
        public void openLoad() { openLoad(null); }

        public void openLoad(Runnable onDelete) { new SaveWindow(this, false, onDelete).open(); }

        public void openSave() { new SaveWindow(this, true, null).open(); }

        public void quickSave() { save(file(0)); }

        public void quickLoad() {
            Path path = file(0);
            if (Files.notExists(path)) {
                message("save.noQuickSave");
                return;
            }
            load(path);
        }

        private void confirmLoad(Path path) {
            new ConfirmationWindow(stage, text("save.replace"), text("menu.loadGame"), () -> load(path)).open();
        }

        public Runnable continueAction() {
            Path latest = null;
            long time = 0;
            for (int i = 0; i <= SLOTS; i++) {
                Path path = file(i);
                long modified = path.toFile().lastModified();
                if (modified > time) {
                    latest = path;
                    time = modified;
                }
            }
            Path selected = latest;
            return selected == null ? null : () -> load(selected);
        }

        private void load(Path path) {
            try {
                var state = GameState.load(path);
                Gdx.app.postRunnable(() -> start.accept(state));
            } catch (IOException | RuntimeException error) {
                Gdx.app.error("SaveWindow", "Cannot load " + path, error);
                String reason = error.getMessage();
                if (error instanceof GameState.BuildMismatchException mismatch) {
                    reason = mismatch.savedBuild == null ? text("save.missingBuild")
                        : text("save.buildMismatch");
                } else if (error instanceof java.nio.file.NoSuchFileException) {
                    reason = text("save.notFound");
                } else if (reason == null || reason.isBlank()) {
                    reason = error.getClass().getSimpleName();
                }
                message("save.loadFailed", reason);
            }
        }

        private void save(Path path) {
            try {
                writer.save(path);
            } catch (IOException | RuntimeException error) {
                Gdx.app.error("SaveWindow", "Cannot save " + path, error);
                message("save.failed");
                return;
            }
            message("save.success");
        }

        private void message(String key) {
            message(key, null);
        }

        private void message(String key, String reason) {
            new ModalWindow(stage, reason == null ? 290 : 400, text(key)) {
                {
                    if (reason != null) {
                        var label = new UiLabel(reason, stage.theme().label, Align.center);
                        label.setWrap(true);
                        label.setWidth(400);
                        content.add(label).growX().padBottom(10).row();
                    }
                    content.add(new UiButton("OK", stage.theme().primary, this::requestClose)).growX().height(38);
                }
            }.open();
        }
    }

    private SaveWindow(Actions actions, boolean saving, Runnable onDelete) {
        super(actions.stage(), saving ? 380 : 573, text(saving ? "menu.saveGame" : "menu.loadGame"));
        populate(actions, saving, onDelete);
    }

    private void populate(Actions actions, boolean saving, Runnable onDelete) {
        content.clearChildren();
        content.defaults().growX().height(38).spaceBottom(5);
        for (int i = saving ? 1 : 0; i <= SLOTS; i++) {
            Path path = file(i);
            long modified = path.toFile().lastModified();
            String name = i == 0 ? text("menu.quickSave") : text("save.slot") + " " + i;
            String date = modified == 0 ? text("save.empty") : DATE.format(Instant.ofEpochMilli(modified));
            Runnable click = null;
            if (saving) {
                Runnable write = () -> {
                    requestClose();
                    actions.save(path);
                };
                click = modified == 0 ? write : () -> new ConfirmationWindow(stage,
                    text("save.overwrite"), text("menu.saveGame"), write).open();
            } else if (modified != 0) {
                String build;
                try {
                    build = GameState.savedBuildNumber(path);
                } catch (IOException | RuntimeException error) {
                    build = null;
                }
                date += "   " + format("menu.buildNumber", build == null ? "?" : build);
                click = i == 0 || actions.writer() == null ? () -> actions.load(path)
                    : () -> actions.confirmLoad(path);
            }
            content.add(new UiButton(name + "   " + date, stage.theme().primary, click));
            if (!saving && modified != 0) {
                content.add(new UiButton("", stage.theme().close, () ->
                    new ConfirmationWindow(stage, format("save.confirmDelete", name), text("save.delete"), () -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException error) {
                            Gdx.app.error("SaveWindow", "Cannot delete " + path, error);
                            actions.message("save.deleteError");
                            return;
                        }
                        populate(actions, false, onDelete);
                        if (onDelete != null) onDelete.run();
                    }).open())).expand(0, 0).width(28).padLeft(5);
            }
            content.row();
        }
    }
}
