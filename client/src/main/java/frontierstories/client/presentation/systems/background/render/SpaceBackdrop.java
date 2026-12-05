package frontierstories.client.presentation.systems.background.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.resolvers.ClasspathFileHandleResolver;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import frontierstories.client.presentation.systems.background.render.BackdropData.Layer;

import java.util.List;

import static frontierstories.client.presentation.systems.background.render.BackgroundSprites.wrap;

public final class SpaceBackdrop implements Disposable {
    private static final float CAMERA_ORIGIN = 0f;
    private static final float DEFAULT_ZOOM = 1f;

    private final SpriteBatch batch = new SpriteBatch();
    private final Matrix4 backdropProjection = new Matrix4();
    private final ShaderProgram dustShader = new ShaderProgram(
        Gdx.files.classpath("shaders/backgrounds/dust.vert"),
        Gdx.files.classpath("shaders/backgrounds/dust.frag"));
    private final BackgroundSprites sprites;
    private final BackgroundStars stars;
    private final BackgroundDrift drift;
    private final List<Layer> layers;
    private final float updatesPerSecond;
    private final AssetManager assets;

    public static SpaceBackdrop load() {
        var assets = new AssetManager(new ClasspathFileHandleResolver());
        try {
            var data = BackdropData.queueAssets(assets);
            assets.finishLoading();
            return new SpaceBackdrop(assets, data);
        } catch (RuntimeException exception) {
            assets.dispose();
            throw exception;
        }
    }

    private SpaceBackdrop(AssetManager assets, BackdropData data) {
        this.assets = assets;
        if (!dustShader.isCompiled()) {
            String log = dustShader.getLog();
            disposeGraphics();
            throw new IllegalStateException(log);
        }

        var settings = data.settings();
        updatesPerSecond = settings.updatesPerSecond();
        layers = data.layers();
        sprites = new BackgroundSprites(batch, assets);
        stars = new BackgroundStars(sprites, settings);
        for (var layer : layers) {
            sprites.texture(layer.texture()).setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        }
        drift = new BackgroundDrift(sprites, data.objects(), settings);
    }

    public void draw(Viewport viewport, double animationTime) {
        draw(viewport.getCamera().combined, viewport.getWorldWidth(), viewport.getWorldHeight(),
            CAMERA_ORIGIN, CAMERA_ORIGIN, DEFAULT_ZOOM, animationTime);
    }

    private void draw(Matrix4 projection, float width, float height, float cameraX, float cameraY,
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

    private void drawLayer(Layer layer, float width, float height, float cameraX, float cameraY, float time) {
        var texture = sprites.texture(layer.texture());
        float tileWidth = texture.getWidth();
        float tileHeight = texture.getHeight();
        float parallax = 1f - layer.slowness();
        float originX = (width - tileWidth) * 0.5f - cameraX * parallax;
        float originY = (height - tileHeight) * 0.5f - cameraY * parallax;
        originX += layer.velocity().x() * time;
        originY += layer.velocity().y() * time;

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
        sprites.dispose();
        disposeGraphics();
        assets.dispose();
    }

    private void disposeGraphics() {
        batch.dispose();
        dustShader.dispose();
    }
}
