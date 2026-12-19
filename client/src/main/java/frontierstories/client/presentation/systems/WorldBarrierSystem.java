package frontierstories.client.presentation.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.common.ecs.Entity;

import static frontierstories.common.simulation.WorldBounds.LIMIT;

public final class WorldBarrierSystem extends PresentationSystem {
    private static final float DEPTH = 64;

    private final ShaderProgram fog;

    private final Mesh triangle;

    private float time;

    public WorldBarrierSystem(PresentationContext context) {
        super(context);
        fog = new ShaderProgram(Gdx.files.classpath("shaders/postprocessing.vert"),
            Gdx.files.classpath("shaders/world-fog.frag"));
        if (!fog.isCompiled()) throw new IllegalStateException(fog.getLog());
        triangle = new Mesh(true, 3, 0, new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"));
        triangle.setVertices(new float[]{-1, -1, 3, -1, -1, 3});
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        var camera = (OrthographicCamera) context().viewport().getCamera();
        float width = camera.viewportWidth * camera.zoom;
        float height = camera.viewportHeight * camera.zoom;
        if (Math.abs(camera.position.x) + width / 2 < LIMIT - DEPTH
                && Math.abs(camera.position.y) + height / 2 < LIMIT - DEPTH) return;
        time += delta;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        fog.bind();
        fog.setUniformf("u_center", camera.position.x, camera.position.y);
        fog.setUniformf("u_size", width, -height);
        fog.setUniformf("u_limit", (float) LIMIT);
        fog.setUniformf("u_depth", DEPTH);
        fog.setUniformf("u_time", time);
        triangle.render(fog, GL20.GL_TRIANGLES);
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    @Override
    public void dispose() {
        triangle.dispose();
        fog.dispose();
    }
}
