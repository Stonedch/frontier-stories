package frontierstories.client.presentation.systems.background.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class SpaceBackdrop implements Disposable {
    private record Layer(Texture texture, float slowness, boolean generated) { }

    private final SpriteBatch batch = new SpriteBatch();

    private final Matrix4 backdropProjection = new Matrix4();

    private final List<Layer> layers = new ArrayList<>();

    public static Supplier<SpaceBackdrop> queue(AssetManager assets) {
        var config = new JsonReader().parse(Gdx.files.classpath("data/backgrounds/backdrop.json")).get("layers");
        for (var layer : config) {
            if (layer.has("texture")) assets.load(layer.getString("texture"), Texture.class);
        }
        return () -> new SpaceBackdrop(assets, config);
    }

    private SpaceBackdrop(AssetManager assets, JsonValue config) {
        for (var layer : config) {
            boolean generated = layer.has("stars");
            var texture = generated ? BackgroundStars.generate(layer.get("stars"))
                : assets.get(layer.getString("texture"), Texture.class);
            texture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
            layers.add(new Layer(texture, layer.getFloat("slowness"), generated));
        }
    }

    public void draw(Viewport viewport, boolean animated) {
        var camera = (OrthographicCamera) viewport.getCamera();
        float width = viewport.getWorldWidth() * camera.zoom;
        float height = viewport.getWorldHeight() * camera.zoom;
        batch.setProjectionMatrix(backdropProjection.setToOrtho2D(0, height, width, -height));
        batch.begin();
        for (var layer : layers) {
            var texture = layer.texture();
            float parallax = animated ? 1f - layer.slowness() : 0f;
            float u = 0.5f + (camera.position.x * parallax - width * 0.5f) / texture.getWidth();
            float v = 0.5f + (camera.position.y * parallax - height * 0.5f) / texture.getHeight();
            batch.draw(texture, 0, 0, width, height, u, v, u + width / texture.getWidth(), v + height / texture.getHeight());
        }
        batch.end();
    }

    @Override
    public void dispose() {
        for (var layer : layers) {
            if (layer.generated()) layer.texture().dispose();
        }
        batch.dispose();
    }
}
