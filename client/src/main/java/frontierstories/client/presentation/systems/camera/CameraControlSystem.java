package frontierstories.client.presentation.systems.camera;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import frontierstories.client.config.CameraSettings;
import frontierstories.client.input.InputAction;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.WorldBounds;

import static frontierstories.client.input.InputActions.CAMERA_BOOST;
import static frontierstories.client.input.InputActions.CAMERA_DOWN;
import static frontierstories.client.input.InputActions.CAMERA_DRAG;
import static frontierstories.client.input.InputActions.CAMERA_LEFT;
import static frontierstories.client.input.InputActions.CAMERA_RIGHT;
import static frontierstories.client.input.InputActions.CAMERA_UP;
import static frontierstories.client.input.InputActions.CAMERA_ZOOM_IN;
import static frontierstories.client.input.InputActions.CAMERA_ZOOM_OUT;

public final class CameraControlSystem extends PresentationSystem {
    private final CameraSettings settings = new CameraSettings();

    private final Vector2 direction = new Vector2();

    private final OrthographicCamera camera;

    private Entity followed;

    private InputAction followKey;

    private float zoom = settings.initialZoom();

    public CameraControlSystem(PresentationContext context, boolean restored) {
        super(context);
        camera = (OrthographicCamera) context.viewport().getCamera();
        if (restored) zoom = 1f / camera.zoom;
    }

    public void focus(Entity member, InputAction key) {
        var position = member.get(TransformComponent.class);
        if (position == null) return;
        camera.position.set(position.x(), position.y(), camera.position.z);
        camera.update();
        followed = key == null ? null : member;
        followKey = key;
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        var input = context().inputService();
        float steps = input.value(CAMERA_ZOOM_IN) - input.value(CAMERA_ZOOM_OUT);
        zoom = settings.adjustZoom(zoom, steps, context().stage().session().developer());

        if (followed != null) {
            if (input.isPressed(followKey) && !input.isJustReleased(followKey)
                    && context().entityRegistry().contains(followed) && followed.get(TransformComponent.class) != null) {
                camera.zoom = 1f / zoom;
                focus(followed, followKey);
                return;
            }
            followed = null;
            followKey = null;
        }

        direction.setZero();
        if (input.isPressed(CAMERA_UP)) direction.y--;
        if (input.isPressed(CAMERA_DOWN)) direction.y++;
        if (input.isPressed(CAMERA_LEFT)) direction.x--;
        if (input.isPressed(CAMERA_RIGHT)) direction.x++;
        float scale = 1f / zoom;
        int dragX = input.dragX(CAMERA_DRAG);
        int dragY = input.dragY(CAMERA_DRAG);
        if (direction.isZero() && dragX == 0 && dragY == 0 && camera.zoom == scale
                && WorldBounds.contains(camera.position.x, camera.position.y)) {
            return;
        }

        camera.zoom = scale;
        float speed = settings.panSpeed();
        if (input.isPressed(CAMERA_BOOST)) {
            speed *= settings.boostMultiplier();
        }
        direction.nor().scl(speed * delta * scale);
        var viewport = context().viewport();
        if (viewport.getScreenWidth() > 0 && viewport.getScreenHeight() > 0) {
            direction.x -= dragX * viewport.getWorldWidth() * scale / viewport.getScreenWidth();
            direction.y -= dragY * viewport.getWorldHeight() * scale / viewport.getScreenHeight();
        }
        camera.translate(direction.x, direction.y, 0f);
        camera.position.x = WorldBounds.clamp(camera.position.x);
        camera.position.y = WorldBounds.clamp(camera.position.y);
        camera.update();
    }
}
