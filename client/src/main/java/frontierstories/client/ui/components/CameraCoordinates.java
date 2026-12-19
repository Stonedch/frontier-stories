package frontierstories.client.ui.components;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.text.UiLabel;

public final class CameraCoordinates extends UiLabel {
    private final Camera camera;

    private int x;

    private int y;

    public CameraCoordinates(UiTheme theme, Camera camera) {
        super("", theme.label, Align.right);
        this.camera = camera;
        setTouchable(Touchable.disabled);
        refresh();
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        refresh();
    }

    private void refresh() {
        int nextX = Math.round(camera.position.x);
        int nextY = Math.round(camera.position.y);
        if (x == nextX && y == nextY && getText().length() > 0) return;
        x = nextX;
        y = nextY;
        setText("X: " + x + "  Y: " + y);
    }
}
