package frontierstories.client.ui.components;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.common.simulation.TileMap;

public final class TileGrid extends Actor {
    private final PresentationContext context;

    private final UiLabel coordinates;

    private final Drawable line;

    private final Drawable axis;

    private final Vector2 point = new Vector2();

    private TileMap.Cell previous;

    public TileGrid(PresentationContext context, UiLabel coordinates) {
        this.context = context;
        this.coordinates = coordinates;
        line = context.stage().theme().swatch("B0D6FF40");
        axis = context.stage().theme().swatch("72D9FFBB");
        setTouchable(Touchable.disabled);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        context.viewport().unproject(point.set(Gdx.input.getX(), Gdx.input.getY()));
        var cell = TileMap.Cell.at(point.x, point.y);
        if (!cell.equals(previous)) {
            coordinates.setText("X " + cell.x() + "     Y " + cell.y());
            previous = cell;
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        var camera = (OrthographicCamera) context.viewport().getCamera();
        float width = getStage().getWidth();
        float height = getStage().getHeight();
        float dx = width * TileMap.SIZE / (camera.viewportWidth * camera.zoom);
        float dy = height * TileMap.SIZE / (camera.viewportHeight * camera.zoom);
        float originX = width / 2 - camera.position.x * dx / TileMap.SIZE;
        float originY = height / 2 + camera.position.y * dy / TileMap.SIZE;
        for (float x = originX % dx; x < width; x += dx) {
            line.draw(batch, Math.round(x), 0, 1, height);
        }
        for (float y = originY % dy; y < height; y += dy) {
            line.draw(batch, 0, Math.round(y), width, 1);
        }
        axis.draw(batch, Math.round(originX), 0, 2, height);
        axis.draw(batch, 0, Math.round(originY), width, 2);
    }
}
