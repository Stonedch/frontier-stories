package frontierstories.client.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ConfirmationWindow;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.Identifier;
import frontierstories.common.simulation.TileTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.function.Consumer;

import frontierstories.common.prototypes.PrototypeRegistry;

import static frontierstories.client.localization.Localization.format;
import static frontierstories.client.localization.Localization.text;

public final class TemplateWindow extends ModalWindow {
    static final Path DIRECTORY = Path.of(System.getProperty("user.home"), ".frontier-stories", "templates");

    private record TemplateFile(Path file, TileTemplate template) { }

    private final Consumer<TileTemplate> spawn;

    public TemplateWindow(UiStage stage, Consumer<TileTemplate> spawn) {
        super(stage, 480, text("developer.spawnTemplate"));
        this.spawn = spawn;
        content.top().defaults().growX().space(6);
        listTemplates();
    }

    private void listTemplates() {
        content.clearChildren();
        content.add(new UiLabel(text("template.library"), stage.theme().title, Align.left)).padTop(10).row();
        var templates = new ArrayList<TemplateFile>();
        boolean failed = false;
        if (Files.isDirectory(DIRECTORY)) {
            var prototypes = PrototypeRegistry.load();
            var ids = prototypes.tiles().stream().map(tile -> tile.id()).toList();
            try (var files = Files.newDirectoryStream(DIRECTORY, "*.json")) {
                for (var file : files) {
                    try {
                        var template = TileTemplate.read(file, prototypes);
                        for (var tile : template.tiles()) {
                            if (!ids.contains(Identifier.parse(tile.id()))) throw new IOException(tile.id());
                        }
                        templates.add(new TemplateFile(file, template));
                    } catch (IOException | RuntimeException error) {
                        Gdx.app.error("TemplateWindow", file.toString(), error);
                        failed = true;
                    }
                }
            } catch (IOException error) {
                Gdx.app.error("TemplateWindow", DIRECTORY.toString(), error);
                failed = true;
            }
        }
        var theme = stage.theme();
        if (failed || templates.isEmpty()) {
            content.add(new UiLabel(text(failed ? "template.error" : "template.empty"), theme.label, Align.left)).row();
        }
        templates.sort(Comparator.comparing((TemplateFile v) -> v.template.key()).thenComparing(TemplateFile::file));
        for (var selected : templates) {
            var template = selected.template;
            String id = selected.file.getFileName().toString();
            String title = "#" + id.substring(0, Math.min(6, id.length())) + "  " + template.key()
                + (template.name() == null ? "" : " / " + template.name());
            var label = new UiLabel(title, theme.label, Align.left);
            label.setEllipsis(true);
            var row = new Table();
            row.add(label).minWidth(0).growX().padRight(8);
            row.add(new UiButton(text("template.spawn"), theme.primary, () -> {
                spawn.accept(template);
                requestClose();
            })).size(94, 34);
            row.add(new UiButton(text("template.delete"), theme.danger, () ->
                new ConfirmationWindow(stage, format("template.confirmDelete", title), text("template.delete"),
                    () -> delete(selected.file)).open())).size(94, 34).padLeft(6);
            content.add(row).row();
        }
    }

    private void delete(Path file) {
        if (getStage() != stage || !stage.session().general().developerMode()) return;
        try {
            Files.delete(file);
            listTemplates();
        } catch (IOException error) {
            Gdx.app.error("TemplateWindow", file.toString(), error);
            listTemplates();
            content.add(new UiLabel(text("template.deleteError"), stage.theme().label, Align.left)).row();
        }
    }
}
