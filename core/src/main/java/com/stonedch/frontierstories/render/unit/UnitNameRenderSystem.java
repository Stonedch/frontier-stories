package com.stonedch.frontierstories.render.unit;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.palette.PaletteSettings;
import com.stonedch.frontierstories.features.unit.Unit;

import java.util.List;

public final class UnitNameRenderSystem {
    private static final float NAME_SCALE = 0.4f;
    private static final float NAME_GAP = 3f;

    private final Color nameColor;
    private final Color nameShadow;
    private final BitmapFont font;
    private final GlyphLayout nameLayout = new GlyphLayout();

    public UnitNameRenderSystem(PaletteSettings palette, BitmapFont font) {
        this.font = font;
        nameColor = new Color(palette.text);
        nameShadow = new Color(palette.background);
    }

    public void render(Batch batch, List<Unit> selected, Matrix4 projection) {
        if (selected.isEmpty()) {
            return;
        }
        var data = font.getData();
        float scaleX = data.scaleX;
        float scaleY = data.scaleY;
        boolean integerPositions = font.usesIntegerPositions();
        batch.setProjectionMatrix(projection);
        batch.begin();
        try {
            data.setScale(NAME_SCALE);
            font.setUseIntegerPositions(false);
            drawNames(batch, font, selected);
        } finally {
            font.setUseIntegerPositions(integerPositions);
            data.setScale(scaleX, scaleY);
            batch.end();
        }
    }

    private void drawNames(Batch batch, BitmapFont font, List<Unit> selected) {
        for (var member : selected) {
            var position = member.position();
            var personalData = member.personalData();
            if (position == null || personalData == null) {
                continue;
            }

            String name = personalData.displayName();
            if (name.isEmpty()) {
                continue;
            }
            nameLayout.setText(font, name, nameShadow, 0f, Align.left, false);
            float x = position.x() - nameLayout.width / 2f;
            float y = -position.y() + SpriteRenderSystem.UNIT_SIZE / 2f + NAME_GAP + nameLayout.height;
            font.draw(batch, nameLayout, x + 1f, y - 1f);
            nameLayout.setText(font, name, nameColor, 0f, Align.left, false);
            font.draw(batch, nameLayout, x, y);
        }
    }
}
