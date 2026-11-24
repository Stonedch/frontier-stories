package com.stonedch.frontierstories.render.background;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonValue;

import java.util.HashMap;
import java.util.Map;

final class BackgroundSprites implements Disposable {
    private final FileHandle assets = Gdx.files.internal("sprites/backgrounds");
    private final Map<String, Texture> textures = new HashMap<>();
    private final SpriteBatch batch;
    private final Texture white;

    BackgroundSprites(SpriteBatch batch) {
        this.batch = batch;
        var pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        white = new Texture(pixel);
        pixel.dispose();
    }

    void drawOverlay(float width, float height) {
        batch.setColor(Color.WHITE);
        batch.draw(white, 0, 0, width, height, 0, 0, 1, 1);
    }

    void rect(float x, float y, float width, float height, int rgb, float alpha) {
        batch.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, alpha);
        batch.draw(white, floor(x), floor(y), width, height);
    }

    void drawCentered(Texture texture, float x, float y) {
        int width = texture.getWidth();
        int height = texture.getHeight();
        batch.setColor(Color.WHITE);
        batch.draw(texture, floor(x - width * 0.5f), floor(y - height * 0.5f), width, height, 0, 0, 1, 1);
    }

    Texture texture(JsonValue data) {
        return textures.computeIfAbsent(data.getString("texture"), name -> new Texture(assets.child(name)));
    }

    static float wrap(float value, float size) {
        return value - floor(value / size) * size;
    }

    private static float floor(float value) {
        return (float) Math.floor(value);
    }

    @Override
    public void dispose() {
        white.dispose();
        textures.values().forEach(Texture::dispose);
    }
}
