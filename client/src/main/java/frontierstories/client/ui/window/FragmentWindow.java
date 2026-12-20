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
import frontierstories.common.simulation.TileFragment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.function.Consumer;

import frontierstories.common.prototypes.PrototypeRegistry;

import static frontierstories.client.localization.Localization.format;
import static frontierstories.client.localization.Localization.text;

public final class FragmentWindow extends ModalWindow {
    static final Path DIRECTORY = Path.of(System.getProperty("user.home"), ".frontier-stories", "fragments");

    private record FragmentFile(Path file, TileFragment fragment) { }

    private final Consumer<TileFragment> spawn;

    public FragmentWindow(UiStage stage, Consumer<TileFragment> spawn) {
        super(stage, 480, text("developer.spawnFragment"));
        this.spawn = spawn;
        content.top().defaults().growX().space(6);
        listFragments();
    }

    private void listFragments() {
        content.clearChildren();
        content.add(new UiLabel(text("fragment.library"), stage.theme().title, Align.left)).padTop(10).row();
        var fragments = new ArrayList<FragmentFile>();
        boolean failed = false;
        if (Files.isDirectory(DIRECTORY)) {
            var prototypes = PrototypeRegistry.load();
            var ids = prototypes.tiles().stream().map(tile -> tile.id()).toList();
            try (var files = Files.newDirectoryStream(DIRECTORY, "*.json")) {
                for (var file : files) {
                    try {
                        var fragment = TileFragment.read(file, prototypes);
                        for (var tile : fragment.tiles()) {
                            if (!ids.contains(Identifier.parse(tile.id()))) throw new IOException(tile.id());
                        }
                        fragments.add(new FragmentFile(file, fragment));
                    } catch (IOException | RuntimeException error) {
                        Gdx.app.error("FragmentWindow", file.toString(), error);
                        failed = true;
                    }
                }
            } catch (IOException error) {
                Gdx.app.error("FragmentWindow", DIRECTORY.toString(), error);
                failed = true;
            }
        }
        var theme = stage.theme();
        if (failed || fragments.isEmpty()) {
            content.add(new UiLabel(text(failed ? "fragment.error" : "fragment.empty"), theme.label, Align.left)).row();
        }
        fragments.sort(Comparator.comparing((FragmentFile v) -> v.fragment.key()).thenComparing(FragmentFile::file));
        for (var selected : fragments) {
            var fragment = selected.fragment;
            String id = selected.file.getFileName().toString();
            String title = "#" + id.substring(0, Math.min(6, id.length())) + "  " + fragment.key()
                + (fragment.name() == null ? "" : " / " + fragment.name());
            var label = new UiLabel(title, theme.label, Align.left);
            label.setEllipsis(true);
            var row = new Table();
            row.add(label).minWidth(0).growX().padRight(8);
            row.add(new UiButton(text("fragment.spawn"), theme.primary, () -> {
                spawn.accept(fragment);
                requestClose();
            })).size(94, 34);
            row.add(new UiButton(text("fragment.delete"), theme.danger, () ->
                new ConfirmationWindow(stage, format("fragment.confirmDelete", title), text("fragment.delete"),
                    () -> delete(selected.file)).open())).size(94, 34).padLeft(6);
            content.add(row).row();
        }
    }

    private void delete(Path file) {
        if (getStage() != stage || !stage.session().general().developerMode()) return;
        try {
            Files.delete(file);
            listFragments();
        } catch (IOException error) {
            Gdx.app.error("FragmentWindow", file.toString(), error);
            listFragments();
            content.add(new UiLabel(text("fragment.deleteError"), stage.theme().label, Align.left)).row();
        }
    }
}
