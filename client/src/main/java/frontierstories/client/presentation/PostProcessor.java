package frontierstories.client.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ScreenUtils;
import frontierstories.client.config.PostProcessingSettings;

public final class PostProcessor implements Disposable {
    private final PostProcessingSettings settings;

    private ShaderProgram shader;

    private Mesh triangle;

    private FrameBuffer scene;

    private FrameBuffer glow;

    private FrameBuffer scratch;

    public PostProcessor(PostProcessingSettings settings) {
        this.settings = settings;
    }

    public void render(PresentationPipeline presentation, float delta, double elapsedSeconds) {
        int width = Gdx.graphics.getBackBufferWidth();
        int height = Gdx.graphics.getBackBufferHeight();
        if (!settings.enabled() || width <= 0 || height <= 0) {
            presentation.update(delta);
            return;
        }
        prepare(width, height);
        scene.begin();
        try {
            ScreenUtils.clear(0, 0, 0, 1);
            presentation.update(delta);
        } finally {
            scene.end();
        }

        Gdx.gl.glDisable(GL20.GL_BLEND);
        shader.bind();
        shader.setUniformi("u_image", 0);
        shader.setUniformi("u_glow", 1);
        if (glow != null) {
            shader.setUniformf("u_threshold", settings.bloomThreshold);
            pass(scene, glow, 0, 0.5f / width, 0.5f / height);
            float step = settings.bloomRadius / 3.230769f;
            pass(glow, scratch, 1, step / width, 0);
            pass(scratch, glow, 1, 0, step / height);
            glow.getColorBufferTexture().bind(1);
        }
        scene.getColorBufferTexture().bind(0);
        shader.setUniformi("u_pass", 2);
        shader.setUniformf("u_intensity", settings.bloomIntensity);
        shader.setUniformf("u_vignette", settings.vignetteStart, settings.vignetteEnd, settings.vignetteIntensity);
        shader.setUniformf("u_grade", settings.contrast, settings.saturation, settings.temperature, settings.shadowTint);
        float frame = (float) (Math.floor(elapsedSeconds * settings.grainFps) % 4096);
        shader.setUniformf("u_grain", settings.grainIntensity, settings.grainPixelSize, frame);
        triangle.render(shader, GL20.GL_TRIANGLES);
        Gdx.gl.glActiveTexture(GL20.GL_TEXTURE1);
        Gdx.gl.glBindTexture(GL20.GL_TEXTURE_2D, 0);
        Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
    }

    private void pass(FrameBuffer input, FrameBuffer output, int mode, float dx, float dy) {
        output.begin();
        try {
            input.getColorBufferTexture().bind(0);
            shader.setUniformi("u_pass", mode);
            shader.setUniformf("u_step", dx, dy);
            triangle.render(shader, GL20.GL_TRIANGLES);
        } finally {
            output.end();
        }
    }

    private void prepare(int width, int height) {
        if (shader == null) {
            shader = new ShaderProgram(Gdx.files.classpath("shaders/postprocessing.vert"),
                Gdx.files.classpath("shaders/postprocessing.frag"));
            if (!shader.isCompiled()) throw new IllegalStateException(shader.getLog());
            triangle = new Mesh(true, 3, 0, new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"));
            triangle.setVertices(new float[]{-1, -1, 3, -1, -1, 3});
        }
        if (scene != null && scene.getWidth() == width && scene.getHeight() == height) return;
        releaseBuffers();
        scene = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
        scene.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        if (settings.bloomIntensity > 0) {
            glow = halfSize(width, height);
            scratch = halfSize(width, height);
        }
    }

    private static FrameBuffer halfSize(int width, int height) {
        var buffer = new FrameBuffer(Pixmap.Format.RGBA8888, (width + 1) / 2, (height + 1) / 2, false);
        buffer.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return buffer;
    }

    private void releaseBuffers() {
        if (scene != null) scene.dispose();
        if (glow != null) glow.dispose();
        if (scratch != null) scratch.dispose();
        scene = null;
        glow = null;
        scratch = null;
    }

    @Override
    public void dispose() {
        releaseBuffers();
        if (triangle != null) triangle.dispose();
        if (shader != null) shader.dispose();
    }
}
