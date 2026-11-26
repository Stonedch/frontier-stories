package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;
import com.stonedch.frontierstories.ui.kit.window.MarkdownWindow;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class CreditsWindow extends FloatingWindow {
    private static final String CREDITS_PATH = "credits.json";

    private final Credits credits = loadCredits();
    private final Table entries = new Table();
    private final ScrollPane scrollPane = new ScrollPane(entries);

    public CreditsWindow() {
        super(Localization.getInstance().get("menu.credits"));
        entries.top().left();
        entries.defaults().growX().left().spaceBottom(8f);
        scrollPane.setScrollingDisabled(true, false);
        scrollPane.setOverscroll(false, false);
        getContentTable().add(scrollPane).grow().minWidth(280f).prefWidth(420f).minHeight(new Value() {
            @Override
            public float get(Actor context) {
                return Math.min(entries.getPrefHeight(), 248f);
            }
        });
        refreshLanguage();
    }

    @Override
    protected void updateLanguage() {
        var localization = Localization.getInstance();
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        getTitleLabel().setText(localization.get("menu.credits"));
        entries.clearChildren();

        for (var credit : credits.authors()) {
            Actor name;
            if (credit.url().startsWith("https://") || credit.url().startsWith("http://")) {
                name = entryLink(credit.name(), () -> Gdx.net.openURI(credit.url()));
            } else {
                var label = new UiLabel(credit.name(), font, palette.text);
                label.setEllipsis(true);
                name = label;
            }
            addEntry(name, credit.role(), !credit.role().isEmpty());
        }
        for (String directory : credits.assets()) {
            var link = entryLink(directory, () -> new MarkdownWindow(directory, directory + "/ATTRIBUTION.md").open(getStage()));
            addEntry(link, "", true);
        }
    }

    private UiButton entryLink(String text, Runnable onClick) {
        var palette = SettingsLoader.getInstance().palette;
        var link = new UiButton(text, UiFonts.getInstance().primary(), palette, UiDrawables.getInstance());
        link.pad(0f, 0f, 0f, 8f);
        var style = link.getStyle();
        style.up = null;
        style.over = null;
        style.down = null;
        style.fontColor = new Color(palette.accent);
        style.overFontColor = new Color(palette.tint(palette.accent, palette.text, 0.35f));
        style.downFontColor = style.overFontColor;
        link.getLabel().setEllipsis(true);
        link.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onClick.run();
            }
        });
        return link;
    }

    private void addEntry(Actor name, String role, boolean showDots) {
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var row = new Table();
        row.pad(8f, 12f, 8f, 12f);
        row.add(name).minWidth(64f).height(28f).left();
        if (showDots) {
            float dotAdvance = font.getData().getGlyph('.').xadvance * font.getScaleX();
            var dots = new UiLabel("", font, palette.mutedText) {
                @Override
                protected void sizeChanged() {
                    super.sizeChanged();
                    setText(".".repeat(Math.max(0, (int) (getWidth() / dotAdvance))));
                }
            };
            row.add(dots).growX().minWidth(0f).prefWidth(0f).padLeft(8f).padRight(role.isEmpty() ? 0f : 4f);
        }
        if (!role.isEmpty()) {
            var label = new UiLabel(role, font, palette.mutedText);
            label.setEllipsis(true);
            label.setAlignment(Align.right);
            row.add(label).minWidth(0f).maxWidth(180f).right();
        }
        entries.add(row).row();
    }

    @Override
    public void open(Stage stage) {
        boolean alreadyOpen = getStage() == stage;
        super.open(stage);
        if (!alreadyOpen) {
            scrollPane.setScrollY(0f);
        }
        stage.setScrollFocus(scrollPane);
    }

    private static Credits loadCredits() {
        try {
            var root = new JsonReader().parse(Gdx.files.classpath(CREDITS_PATH));
            if (root.isArray()) {
                return new Credits(readAuthors(root), List.of());
            }
            if (!root.isObject()) {
                throw new SerializationException("Credits must contain an object with authors and assets");
            }
            return new Credits(readAuthors(root.get("authors")), readAssets(root.get("assets")));
        } catch (GdxRuntimeException exception) {
            Gdx.app.error("CreditsWindow", "Could not load " + CREDITS_PATH, exception);
            return new Credits(List.of(), List.of());
        }
    }

    private static List<Credit> readAuthors(JsonValue authors) {
        if (authors == null || !authors.isArray()) {
            return List.of();
        }

        var credits = new ArrayList<Credit>();
        for (var entry : authors) {
            if (!entry.isObject()) {
                continue;
            }
            String name = readText(entry, "name");
            if (!name.isEmpty()) {
                credits.add(new Credit(name, readText(entry, "url"), readText(entry, "role")));
            }
        }
        return List.copyOf(credits);
    }

    private static String readText(JsonValue entry, String key) {
        var value = entry.get(key);
        return value != null && value.isString() ? value.asString().strip() : "";
    }

    private static List<String> readAssets(JsonValue assets) {
        if (assets == null || !assets.isArray()) {
            return List.of();
        }

        var directories = new LinkedHashSet<String>();
        for (var entry : assets) {
            if (entry.isString()) {
                String directory = entry.asString().strip();
                if (directory.matches("[A-Za-z0-9_-][A-Za-z0-9_. -]*(/[A-Za-z0-9_-][A-Za-z0-9_. -]*)*")) {
                    directories.add(directory);
                }
            }
        }
        return List.copyOf(directories);
    }

    private record Credits(List<Credit> authors, List<String> assets) {}

    private record Credit(String name, String url, String role) {}
}
