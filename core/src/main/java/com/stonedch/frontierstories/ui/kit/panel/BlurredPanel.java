package com.stonedch.frontierstories.ui.kit.panel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

public final class BlurredPanel implements Disposable {
    private final ShaderProgram shader = new ShaderProgram(
        Gdx.files.classpath("shaders/ui/blurred-panel.vert"),
        Gdx.files.classpath("shaders/ui/blurred-panel.frag"));
    private final SpriteBatch batch;
    private FrameBuffer background;

    public BlurredPanel() {
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException(log);
        }
        batch = new SpriteBatch(1, shader);
        batch.setProjectionMatrix(new Matrix4().setToOrtho2D(0f, 0f, 1f, 1f));
        batch.disableBlending();
    }

    public void begin() {
        int width = Gdx.graphics.getBackBufferWidth();
        int height = Gdx.graphics.getBackBufferHeight();
        if (background == null || background.getWidth() != width || background.getHeight() != height) {
            if (background != null) {
                background.dispose();
            }
            background = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
            background.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
        background.begin();
    }

    public void end(float panelLeft, float panelRight) {
        background.end();
        batch.begin();
        shader.setUniformf("u_panelBounds", panelLeft, panelRight);
        shader.setUniformf("u_step", 3f / Gdx.graphics.getWidth(), 3f / Gdx.graphics.getHeight());
        batch.draw(background.getColorBufferTexture(), 0f, 0f, 1f, 1f, 0f, 0f, 1f, 1f);
        batch.end();
    }

    @Override
    public void dispose() {
        if (background != null) {
            background.dispose();
        }
        batch.dispose();
        shader.dispose();
    }
}
