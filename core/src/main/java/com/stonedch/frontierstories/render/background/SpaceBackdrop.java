package com.stonedch.frontierstories.render.background;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import static com.stonedch.frontierstories.render.background.BackgroundSprites.wrap;

public final class SpaceBackdrop implements Disposable {
    private final SpriteBatch batch = new SpriteBatch();
    private final Matrix4 backdropProjection = new Matrix4();
    private final ShaderProgram dustShader = new ShaderProgram(
        Gdx.files.classpath("shaders/backgrounds/dust.vert"),
        Gdx.files.classpath("shaders/backgrounds/dust.frag"));
    private final BackgroundSprites sprites;
    private final BackgroundStars stars;
    private final BackgroundDrift drift;
    private final JsonValue layers;
    private final float updatesPerSecond;

    public SpaceBackdrop() {
        if (!dustShader.isCompiled()) {
            throw new IllegalStateException(dustShader.getLog());
        }

        var data = new JsonReader().parse(Gdx.files.classpath("data/backgrounds/backdrop.json"));
        var settings = data.get("settings");
        updatesPerSecond = settings.getFloat("updatesPerSecond");
        if (!(updatesPerSecond > 0) || !Float.isFinite(updatesPerSecond)) {
            throw new IllegalArgumentException("updatesPerSecond must be positive and finite");
        }
        layers = data.get("layers");
        sprites = new BackgroundSprites(batch);
        stars = new BackgroundStars(sprites, settings);
        for (var layer : layers) {
            sprites.texture(layer).setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
            stars.loadTextures(layer);
        }
        drift = new BackgroundDrift(sprites, data.get("objects"), settings);
    }

    public void draw(Matrix4 projection, float width, float height, float cameraX, float cameraY,
                     float zoom, double animationTime) {
        float time = (float) (Math.floor(animationTime * updatesPerSecond) / updatesPerSecond);
        float visibleWidth = width / zoom;
        float visibleHeight = height / zoom;
        batch.setProjectionMatrix(backdropProjection.set(projection).scale(zoom, zoom, 1f));
        batch.begin();
        for (var layer : layers) {
            drawLayer(layer, visibleWidth, visibleHeight, cameraX, cameraY, time);
        }
        drift.draw(visibleWidth, visibleHeight, cameraX, cameraY, time);
        batch.end();
        batch.setProjectionMatrix(projection);
        drawDustOverlay(width, height, (float) animationTime);
    }

    private void drawLayer(JsonValue layer, float width, float height, float cameraX, float cameraY, float time) {
        var texture = sprites.texture(layer);
        float tileWidth = texture.getWidth();
        float tileHeight = texture.getHeight();
        float parallax = 1f - layer.getFloat("slowness");
        float originX = (width - tileWidth) * 0.5f - cameraX * parallax;
        float originY = (height - tileHeight) * 0.5f - cameraY * parallax;
        var velocity = layer.get("velocity");
        if (velocity != null) {
            originX += velocity.getFloat(0) * time;
            originY += velocity.getFloat(1) * time;
        }

        float u = wrap(-originX, tileWidth) / tileWidth;
        float v = wrap(-originY, tileHeight) / tileHeight;
        batch.setColor(Color.WHITE);
        batch.draw(texture, 0, 0, width, height, u, v, u + width / tileWidth, v + height / tileHeight);
        stars.draw(layer, originX, originY, width, height, time);
    }

    private void drawDustOverlay(float width, float height, float time) {
        batch.setShader(dustShader);
        batch.begin();
        dustShader.setUniformf("u_time", time);
        dustShader.setUniformf("u_resolution", Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        sprites.drawOverlay(width, height);
        batch.end();
        batch.setShader(null);
    }

    @Override
    public void dispose() {
        batch.dispose();
        dustShader.dispose();
        sprites.dispose();
    }
}
