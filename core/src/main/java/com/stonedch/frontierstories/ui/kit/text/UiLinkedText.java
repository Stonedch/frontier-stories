package com.stonedch.frontierstories.ui.kit.text;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class UiLinkedText extends Widget {
    private static final Pattern TOKENS = Pattern.compile("\\n|[^\\S\\n]+|\\S+");
    private static final Pattern DASHES = Pattern.compile("[\u2010-\u2015\u2212]");
    private static final float RIGHT_PADDING = 12f;

    private final BitmapFont font;
    private final BitmapFontCache cache;
    private final Color textColor;
    private final Color linkColor;
    private final Color tint = new Color();
    private final GlyphLayout measurement = new GlyphLayout();
    private final List<Token> tokens = new ArrayList<>();
    private final List<LinkArea> linkAreas = new ArrayList<>();
    private float contentHeight;
    private float layoutWidth;

    public UiLinkedText(String text, BitmapFont font, int textColor, int linkColor, List<Link> links) {
        this.font = font;
        cache = font.newFontCache();
        this.textColor = new Color(textColor);
        this.linkColor = new Color(linkColor);
        int previous = 0;
        for (var link : links) {
            addTokens(text.substring(previous, link.start()), null);
            addTokens(text.substring(link.start(), link.end()), link.action());
            previous = link.end();
        }
        addTokens(text.substring(previous), null);
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                float fromTop = y - getHeight();
                for (var area : linkAreas) {
                    if (area.bounds().contains(x, fromTop)) {
                        area.action().run();
                        return;
                    }
                }
            }
        });
    }

    private void addTokens(String text, Runnable action) {
        var matcher = TOKENS.matcher(withSupportedDashes(text, font.getData()));
        while (matcher.find()) {
            tokens.add(new Token(matcher.group(), action));
        }
    }

    private static String withSupportedDashes(String text, BitmapFont.BitmapFontData fontData) {
        return DASHES.matcher(text).replaceAll(match -> {
            String dash = match.group();
            return fontData.getGlyph(dash.charAt(0)) == null ? "-" : dash;
        });
    }

    @Override
    protected void sizeChanged() {
        super.sizeChanged();
        if (layoutWidth != getWidth()) {
            layoutWidth = getWidth();
            invalidateHierarchy();
        }
    }

    @Override
    public float getPrefHeight() {
        validate();
        return contentHeight;
    }

    @Override
    public void layout() {
        cache.clear();
        linkAreas.clear();
        if (tokens.isEmpty() || getWidth() <= RIGHT_PADDING) {
            contentHeight = 0f;
            return;
        }

        float availableWidth = getWidth() - RIGHT_PADDING;
        float lineHeight = font.getLineHeight();
        float x = 0f;
        float y = 0f;
        float spacing = 0f;
        for (var token : tokens) {
            String text = token.text();
            if (text.equals("\n")) {
                x = 0f;
                y -= lineHeight;
                spacing = 0f;
                continue;
            }
            if (text.isBlank()) {
                spacing += font.getSpaceXadvance() * text.length();
                continue;
            }

            measurement.setText(font, text);
            float width = measurement.width;
            if (x > 0f && x + spacing + width > availableWidth) {
                x = 0f;
                y -= lineHeight;
                spacing = 0f;
            }
            x += spacing;
            spacing = 0f;
            cache.setColor(token.action() == null ? textColor : linkColor);
            cache.addText(text, x, y);
            if (token.action() != null) {
                linkAreas.add(new LinkArea(new Rectangle(x, y - lineHeight, width, lineHeight), token.action()));
            }
            x += width;
        }
        contentHeight = lineHeight - y;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        var color = getColor();
        cache.tint(tint.set(color.r, color.g, color.b, color.a * parentAlpha));
        cache.setPosition(getX(), getY() + getHeight());
        cache.draw(batch);
    }

    public record Link(int start, int end, Runnable action) {}

    private record Token(String text, Runnable action) {}

    private record LinkArea(Rectangle bounds, Runnable action) {}
}
