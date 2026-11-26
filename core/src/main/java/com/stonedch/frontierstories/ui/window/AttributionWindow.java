package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLinkedText;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;
import com.stonedch.frontierstories.util.Markdown;

import java.util.ArrayList;
import java.util.List;

public final class AttributionWindow extends FloatingWindow {
    private final ScrollPane document;

    public AttributionWindow(String directory) {
        this(directory, directory, Markdown.parse(readText(directory + "/ATTRIBUTION.md")));
    }

    private AttributionWindow(String title, String directory, Markdown.Document attribution) {
        super(title);
        setModal(true);

        var palette = SettingsLoader.getInstance().palette;
        var drawables = UiDrawables.getInstance();
        var font = UiFonts.getInstance().primary();
        var links = new ArrayList<UiLinkedText.Link>();
        for (var link : attribution.links()) {
            String label = attribution.text().substring(link.start(), link.end());
            Runnable action = linkAction(directory, label, link.target());
            if (action != null) {
                links.add(new UiLinkedText.Link(link.start(), link.end(), action));
            }
        }
        var content = new UiLinkedText(attribution.text(), font, palette.text, palette.accent, links);

        var track = new FramedDrawable(drawables, palette.background, palette.background);
        var thumb = new FramedDrawable(drawables, palette.border, palette.border);
        thumb.setMinWidth(6f);
        thumb.setMinHeight(24f);
        var style = new ScrollPane.ScrollPaneStyle();
        style.vScroll = track;
        style.vScrollKnob = thumb;
        document = new ScrollPane(content, style);
        document.setFadeScrollBars(false);
        document.setScrollingDisabled(true, false);
        document.setOverscroll(false, false);
        getContentTable().add(document).grow().minSize(340f, 260f).prefWidth(620f);
    }

    @Override
    public void open(Stage stage) {
        super.open(stage);
        stage.setScrollFocus(document);
    }

    private Runnable linkAction(String directory, String label, String target) {
        if (target.startsWith("https://") || target.startsWith("http://")) {
            return () -> Gdx.net.openURI(target);
        }
        // Resolve bundled text documents relative to their attribution directory.
        if (!target.matches("[A-Za-z0-9_-][A-Za-z0-9_.-]*(/[A-Za-z0-9_-][A-Za-z0-9_.-]*)*\\.(txt|md)")) {
            return null;
        }
        return () -> {
            String text = readText(directory + "/" + target);
            var page = target.endsWith(".md") ? Markdown.parse(text) : new Markdown.Document(text, List.of());
            int separator = target.lastIndexOf('/');
            String parent = separator < 0 ? directory : directory + "/" + target.substring(0, separator);
            new AttributionWindow(label, parent, page).open(getStage());
        };
    }

    private static String readText(String path) {
        try {
            return Gdx.files.classpath(path).readString("UTF-8");
        } catch (GdxRuntimeException exception) {
            Gdx.app.error("AttributionWindow", "Could not read " + path, exception);
            return "";
        }
    }
}
