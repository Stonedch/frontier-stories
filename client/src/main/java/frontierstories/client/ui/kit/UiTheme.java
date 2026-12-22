package frontierstories.client.ui.kit;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Disposable;

import frontierstories.client.config.InterfaceSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class UiTheme implements Disposable {
    private final List<Texture> textures = new ArrayList<>();

    private final BitmapFont font;

    private final BitmapFont smallFont;

    private final BitmapFont clockFont;

    public final Label.LabelStyle label;

    public final Label.LabelStyle penalty;

    public final Label.LabelStyle smallLabel;

    public final Label.LabelStyle title;

    public final Label.LabelStyle clockTime;

    public final TextButton.TextButtonStyle accent;

    public final TextButton.TextButtonStyle warning;

    public final ProgressBar.ProgressBarStyle progress = new ProgressBar.ProgressBarStyle();

    public final ScrollPane.ScrollPaneStyle scrollPane = new ScrollPane.ScrollPaneStyle();

    public final Drawable header;

    public final TextButton.TextButtonStyle restore = new TextButton.TextButtonStyle();

    public final TextButton.TextButtonStyle close = new TextButton.TextButtonStyle();

    public final Drawable divider;

    public final Drawable arrowUp;

    public final Drawable arrowDown;

    public final Drawable panel;

    public final Drawable windowPanel;

    public final TextButton.TextButtonStyle primary;

    public final TextButton.TextButtonStyle danger;

    public final TextField.TextFieldStyle textField;

    public final SelectBox.SelectBoxStyle selector;

    private final TextureRegionDrawable white;

    public final float opacity;

    private final float textOpacity;

    private final float pixelsPerUnit;

    private final java.util.Set<Texture> fontPages = new java.util.HashSet<>();

    private final Color shadow;

    private final Color surface;

    private final Color raised;

    private final Color border;

    private final Color text;

    private final Color highlight;

    public UiTheme(InterfaceSettings settings) {
        pixelsPerUnit = settings.scalePercent() / 100f
            * Math.max(1, Gdx.graphics.getBackBufferWidth()) / Math.max(1, Gdx.graphics.getWidth());
        opacity = settings.interfaceOpacityPercent() / 100f;
        textOpacity = settings.textOpacityPercent() / 100f;
        float windowOpacity = settings.windowOpacityPercent() / 100f;
        white = solid(Color.WHITE);
        Color background = Color.valueOf(settings.color("background"));
        surface = Color.valueOf(settings.color("surface"));
        raised = Color.valueOf(settings.color("raised"));
        border = Color.valueOf(settings.color("border"));
        shadow = Color.valueOf(settings.color("shadow"));
        text = Color.valueOf(settings.color("text"));
        Color muted = Color.valueOf(settings.color("muted"));
        Color accentColor = Color.valueOf(settings.color("accent"));
        highlight = Color.valueOf(settings.color("highlight"));
        Color dangerColor = Color.valueOf(settings.color("danger"));

        header = solid(surface, windowOpacity);
        divider = solid(border);
        arrowUp = arrow(true).tint(text);
        arrowDown = arrow(false).tint(text);
        var panelStyle = framedSurface(316, 538, background, border, false);
        panel = panelStyle;
        windowPanel = panelStyle.tint(new Color(1f, 1f, 1f, windowOpacity));
        var generator = new FreeTypeFontGenerator(Gdx.files.classpath("assets/fonts/oswald/Oswald.ttf"));
        try {
            var params = new FreeTypeFontGenerator.FreeTypeFontParameter();
            params.characters = FreeTypeFontGenerator.DEFAULT_CHARS
                + "\u00d7ЁёАБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдежзийклмнопрстуфхцчшщъыьэюя";
            smallFont = generateFont(generator, params, 14);
            font = generateFont(generator, params, 18);

            params.characters = "0123456789:";
            params.kerning = false;
            clockFont = generateFont(generator, params, 18);
            clockFont.setFixedWidthGlyphs("0123456789");
        } finally {
            generator.dispose();
        }
        label = new Label.LabelStyle(font, fontColor(text));
        penalty = new Label.LabelStyle(font, fontColor(dangerColor));
        smallLabel = new Label.LabelStyle(smallFont, fontColor(text));
        clockTime = new Label.LabelStyle(clockFont, fontColor(highlight));
        title = new Label.LabelStyle(font, fontColor(muted));
        progress.background = white.tint(border);
        progress.background.setMinHeight(8);
        progress.knobBefore = white.tint(accentColor);
        progress.knobBefore.setMinHeight(8);
        scrollPane.vScroll = solid(surface);
        scrollPane.vScrollKnob = solid(accentColor);
        scrollPane.vScrollKnob.setMinWidth(6);
        scrollPane.vScrollKnob.setMinHeight(24);
        scrollPane.hScroll = solid(surface);
        scrollPane.hScrollKnob = solid(accentColor);
        scrollPane.hScrollKnob.setMinHeight(6);
        scrollPane.hScrollKnob.setMinWidth(24);
        var arrows = restoreIcon();
        restore.font = font;
        restore.up = arrows.tint(text);
        restore.over = arrows.tint(highlight);
        restore.down = arrows.tint(accentColor);
        var cross = closeIcon();
        close.font = font;
        close.up = cross.tint(text);
        close.over = cross.tint(dangerColor);
        close.down = cross.tint(dangerColor.cpy().lerp(background, 0.25f));

        primary = button(raised, border.cpy().lerp(accentColor, 0.55f));
        danger = button(surface.cpy().lerp(dangerColor, 0.12f), border.cpy().lerp(dangerColor, 0.35f));
        primary.disabled = framedSurface(270, 38, surface, border, true);
        primary.disabledFontColor = fontColor(muted);
        textField = new TextField.TextFieldStyle(font, fontColor(text), solid(highlight), solid(accentColor), primary.up);
        textField.focusedBackground = primary.over;
        accent = toggleButton(accentColor, highlight);
        var options = new com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle(
            font, fontColor(highlight), fontColor(text), accent.checked);
        options.over = accent.over;
        options.down = accent.down;
        var dropdown = new ScrollPane.ScrollPaneStyle(scrollPane);
        dropdown.background = panel;
        selector = new SelectBox.SelectBoxStyle(font, fontColor(text),
            selectorBackground(primary.up, arrowDown), dropdown, options);
        selector.backgroundOver = selectorBackground(primary.over, arrowDown);
        selector.backgroundOpen = selectorBackground(accent.checked, arrowUp);
        selector.backgroundDisabled = selectorBackground(primary.disabled, arrowDown);
        selector.disabledFontColor = fontColor(muted);
        warning = toggleButton(dangerColor, text.cpy().lerp(dangerColor, 0.35f));
    }

    private static Drawable selectorBackground(Drawable face, Drawable arrow) {
        var background = new BaseDrawable(face) {
            @Override
            public void draw(Batch batch, float x, float y, float width, float height) {
                face.draw(batch, x, y, width, height);
                arrow.draw(batch, x + width - 21, y + (height - 8) / 2, 11, 8);
            }
        };
        background.setLeftWidth(10);
        background.setRightWidth(30);
        return background;
    }

    private Color fontColor(Color color) {
        return color.cpy().mul(1f, 1f, 1f, textOpacity);
    }

    private TextButton.TextButtonStyle toggleButton(Color selection, Color selectedText) {
        var style = new TextButton.TextButtonStyle(primary);
        style.up = framedSurface(36, 38, surface, border, true);
        style.over = framedSurface(36, 38, raised, text, true);
        style.down = framedSurface(36, 38, surface, selection, true);
        var selectedFace = surface.cpy().lerp(selection, 0.3f);
        style.checked = framedSurface(36, 38, selectedFace, selection, true);
        style.checkedOver = framedSurface(36, 38, selectedFace, selectedText, true);
        style.checkedFontColor = fontColor(selectedText);
        return style;
    }

    private TextButton.TextButtonStyle button(Color face, Color edge) {
        var style = new TextButton.TextButtonStyle();
        style.font = font;
        style.fontColor = fontColor(text);
        style.up = framedSurface(270, 38, face, edge, true);
        style.over = framedSurface(270, 38, face, text, true);
        style.overFontColor = fontColor(highlight);
        style.down = framedSurface(270, 38, surface, edge, true);
        style.pressedOffsetY = -1;
        return style;
    }

    boolean isFontPage(Texture texture) {
        return fontPages.contains(texture);
    }

    private BitmapFont generateFont(FreeTypeFontGenerator generator,
                                    FreeTypeFontGenerator.FreeTypeFontParameter params, int size) {
        params.size = Math.max(1, Math.round(size * pixelsPerUnit));
        var result = generator.generateFont(params);
        // Convert pixel metrics back to stage units. The viewport cancels this conversion at draw time.
        result.getData().setScale(1f / pixelsPerUnit);
        result.setUseIntegerPositions(false);
        for (var region : result.getRegions()) fontPages.add(region.getTexture());
        return result;
    }

    public BitmapFont titleFont(String title) {
        var generator = new FreeTypeFontGenerator(Gdx.files.classpath("assets/fonts/oswald/Oswald.ttf"));
        try {
            var params = new FreeTypeFontGenerator.FreeTypeFontParameter();
            params.characters = title;
            return generateFont(generator, params, 48);
        } finally {
            generator.dispose();
        }
    }

    private Texture upload(Pixmap map) {
        try {
            var texture = new Texture(map);
            textures.add(texture);
            return texture;
        } finally {
            map.dispose();
        }
    }

    private TextureRegionDrawable arrow(boolean up) {
        var map = new Pixmap(11, 8, Pixmap.Format.RGBA8888);
        map.setBlending(Pixmap.Blending.None);
        map.setColor(1f, 1f, 1f, opacity);
        for (int i = 0; i < 2; i++) {
            int tip = up ? 1 + i : 6 - i;
            int end = up ? 6 + i : 1 - i;
            map.drawLine(0, end, 5, tip);
            map.drawLine(5, tip, 10, end);
        }
        return new TextureRegionDrawable(upload(map));
    }

    private TextureRegionDrawable restoreIcon() {
        var map = new Pixmap(22, 28, Pixmap.Format.RGBA8888);
        map.setBlending(Pixmap.Blending.None);
        map.setColor(1f, 1f, 1f, opacity);
        map.drawLine(16, 8, 12, 12);
        map.drawLine(12, 9, 12, 12);
        map.drawLine(12, 12, 15, 12);

        map.drawLine(5, 19, 9, 15);
        map.drawLine(6, 15, 9, 15);
        map.drawLine(9, 15, 9, 18);
        return new TextureRegionDrawable(upload(map));
    }

    private TextureRegionDrawable closeIcon() {
        var map = new Pixmap(22, 28, Pixmap.Format.RGBA8888);
        map.setBlending(Pixmap.Blending.None);
        map.setColor(1f, 1f, 1f, opacity);
        map.drawLine(5, 8, 16, 19);
        map.drawLine(5, 19, 16, 8);
        return new TextureRegionDrawable(upload(map));
    }

    public Drawable swatch(String hex) {
        return white.tint(Color.valueOf(hex));
    }

    private TextureRegionDrawable solid(Color color) {
        return solid(color, opacity);
    }

    private TextureRegionDrawable solid(Color color, float alpha) {
        var map = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        map.setBlending(Pixmap.Blending.None);
        map.setColor(color.r, color.g, color.b, color.a * alpha);
        map.fill();
        return new TextureRegionDrawable(upload(map));
    }

    private NinePatchDrawable framedSurface(int width, int height, Color base, Color rim, boolean button) {
        var map = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        var random = new Random(42);
        var tint = new Color();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int dx = Math.min(x, width - 1 - x);
                int dy = Math.min(y, height - 1 - y);
                int inset = Math.min(dx, dy);
                boolean border = inset < (button ? 2 : 3);
                float light = 1f + (random.nextFloat() - 0.5f) * (border ? 0.36f : 0.12f);
                if (border && (x > width / 2 && dx == inset || y > height / 2 && dy == inset)) {
                    light *= 0.7f;
                }
                tint.set(border ? rim : base);
                if (button && inset == 0) tint.set(shadow);
                if (button && dx == 5 && dy == 5) tint.set(rim);
                map.drawPixel(x, y, Color.rgba8888(tint.mul(light, light, light, 1f)));
            }
        }
        var patch = new NinePatch(upload(map), 7, 7, 7, 7);
        patch.setColor(new Color(1f, 1f, 1f, opacity));
        var background = new NinePatchDrawable(patch);
        if (!button) background.setMinWidth(14);
        background.setMinHeight(14);
        return background;
    }

    @Override
    public void dispose() {
        textures.forEach(Texture::dispose);
        clockFont.dispose();
        smallFont.dispose();
        font.dispose();
    }
}
